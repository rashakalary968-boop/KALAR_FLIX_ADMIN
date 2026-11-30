-- ============================================================================
-- KALAR FLIX ADMIN - Complete Supabase PostgreSQL Schema & RLS Migration
-- Author: DEADCODER
-- Target: https://ynygmmewrvfhnrzhiihn.supabase.co
-- Safe to run multiple times (idempotent)
-- ============================================================================

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ----------------------------------------------------------------------------
-- 1. Profiles & Admin Access Control (extends auth.users)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    username TEXT,
    email TEXT,
    role TEXT NOT NULL DEFAULT 'user', -- 'admin', 'super_admin', 'content_admin', 'ads_admin', 'user'
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    max_devices INTEGER NOT NULL DEFAULT 2 CHECK (max_devices >= 1 AND max_devices <= 20),
    block_extra_devices BOOLEAN NOT NULL DEFAULT TRUE,
    subscription_plan_id UUID,
    expires_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS username TEXT;
ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS email TEXT;
ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS role TEXT NOT NULL DEFAULT 'user';
ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS is_active BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS max_devices INTEGER NOT NULL DEFAULT 2;
ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS block_extra_devices BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS expires_at TIMESTAMPTZ;
ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();

-- Helper function used across all RLS policies
CREATE OR REPLACE FUNCTION public.is_active_admin()
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT EXISTS (
        SELECT 1
        FROM public.profiles
        WHERE id = auth.uid()
          AND role IN ('admin', 'super_admin', 'content_admin', 'ads_admin')
          AND is_active = TRUE
    );
$$;

ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Users can view own profile" ON public.profiles;
CREATE POLICY "Users can view own profile"
    ON public.profiles FOR SELECT
    USING (auth.uid() = id OR public.is_active_admin());

DROP POLICY IF EXISTS "Admins can manage profiles" ON public.profiles;
CREATE POLICY "Admins can manage profiles"
    ON public.profiles FOR ALL
    USING (public.is_active_admin())
    WITH CHECK (public.is_active_admin());

-- ----------------------------------------------------------------------------
-- 2. Server-Enforced User Devices Control
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.user_devices (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    device_id TEXT NOT NULL,
    device_name TEXT NOT NULL DEFAULT 'Unknown Device',
    os_type TEXT NOT NULL DEFAULT 'Android',
    app_version TEXT,
    last_active_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, device_id)
);

ALTER TABLE public.user_devices ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Users see own devices or admins see all" ON public.user_devices;
CREATE POLICY "Users see own devices or admins see all"
    ON public.user_devices FOR SELECT
    USING (auth.uid() = user_id OR public.is_active_admin());

DROP POLICY IF EXISTS "Admins manage all devices" ON public.user_devices;
CREATE POLICY "Admins manage all devices"
    ON public.user_devices FOR ALL
    USING (public.is_active_admin())
    WITH CHECK (public.is_active_admin());

-- Server-side device limit enforcement trigger
CREATE OR REPLACE FUNCTION public.enforce_device_limit()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_max_devices INTEGER;
    v_block_extra BOOLEAN;
    v_is_active BOOLEAN;
    v_expires_at TIMESTAMPTZ;
    v_current_count INTEGER;
BEGIN
    SELECT max_devices, block_extra_devices, is_active, expires_at
    INTO v_max_devices, v_block_extra, v_is_active, v_expires_at
    FROM public.profiles
    WHERE id = NEW.user_id;

    IF v_is_active IS FALSE THEN
        RAISE EXCEPTION 'ACCOUNT_SUSPENDED: ئەکاونتەکە ڕاگیراوە';
    END IF;

    IF v_expires_at IS NOT NULL AND v_expires_at < NOW() THEN
        RAISE EXCEPTION 'ACCOUNT_EXPIRED: ماوەی ئەکاونتەکە بەسەرچووە';
    END IF;

    SELECT COUNT(*) INTO v_current_count
    FROM public.user_devices
    WHERE user_id = NEW.user_id AND device_id <> NEW.device_id;

    IF COALESCE(v_block_extra, TRUE) AND v_current_count >= COALESCE(v_max_devices, 2) THEN
        RAISE EXCEPTION 'DEVICE_LIMIT_EXCEEDED: سنووری ئامێرە ڕێگەپێدراوەکان تەواو بووە (%/%).',
            v_current_count, COALESCE(v_max_devices, 2);
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_enforce_device_limit ON public.user_devices;
CREATE TRIGGER trg_enforce_device_limit
    BEFORE INSERT ON public.user_devices
    FOR EACH ROW
    EXECUTE FUNCTION public.enforce_device_limit();

-- RPC called by KALAR FLIX viewer app on login/playback
CREATE OR REPLACE FUNCTION public.register_device_session(
    p_device_id TEXT,
    p_device_name TEXT DEFAULT 'Android Device',
    p_os_type TEXT DEFAULT 'Android',
    p_app_version TEXT DEFAULT NULL
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_uid UUID := auth.uid();
    v_record public.user_devices;
BEGIN
    IF v_uid IS NULL THEN
        RAISE EXCEPTION 'UNAUTHENTICATED';
    END IF;

    INSERT INTO public.user_devices (user_id, device_id, device_name, os_type, app_version, last_active_at)
    VALUES (v_uid, p_device_id, p_device_name, p_os_type, p_app_version, NOW())
    ON CONFLICT (user_id, device_id)
    DO UPDATE SET
        device_name = EXCLUDED.device_name,
        os_type = EXCLUDED.os_type,
        app_version = EXCLUDED.app_version,
        last_active_at = NOW()
    RETURNING * INTO v_record;

    RETURN jsonb_build_object(
        'allowed', TRUE,
        'device_id', v_record.device_id,
        'last_active_at', v_record.last_active_at
    );
END;
$$;

-- ----------------------------------------------------------------------------
-- 3. Movies, Series, Animation, Documentaries + Seasons & Episodes
--    (Extends existing public.movies table safely)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.movies (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    title TEXT NOT NULL,
    description TEXT,
    poster_url TEXT,
    video_url TEXT,
    trailer_url TEXT,
    release_year INTEGER,
    genre TEXT,
    content_type TEXT NOT NULL DEFAULT 'movie', -- 'movie', 'series', 'animation', 'documentary'
    qualities TEXT[] NOT NULL DEFAULT ARRAY['720p', '1080p'],
    subtitles TEXT[] NOT NULL DEFAULT ARRAY['کوردی'],
    audio_languages TEXT[] NOT NULL DEFAULT ARRAY['ئینگلیزی'],
    is_featured BOOLEAN NOT NULL DEFAULT FALSE,
    is_recommended BOOLEAN NOT NULL DEFAULT FALSE,
    views_count BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE public.movies ADD COLUMN IF NOT EXISTS content_type TEXT NOT NULL DEFAULT 'movie';
ALTER TABLE public.movies ADD COLUMN IF NOT EXISTS trailer_url TEXT;
ALTER TABLE public.movies ADD COLUMN IF NOT EXISTS qualities TEXT[] NOT NULL DEFAULT ARRAY['720p', '1080p'];
ALTER TABLE public.movies ADD COLUMN IF NOT EXISTS subtitles TEXT[] NOT NULL DEFAULT ARRAY['کوردی'];
ALTER TABLE public.movies ADD COLUMN IF NOT EXISTS audio_languages TEXT[] NOT NULL DEFAULT ARRAY['ئینگلیزی'];
ALTER TABLE public.movies ADD COLUMN IF NOT EXISTS is_featured BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE public.movies ADD COLUMN IF NOT EXISTS is_recommended BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE public.movies ADD COLUMN IF NOT EXISTS views_count BIGINT NOT NULL DEFAULT 0;
ALTER TABLE public.movies ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();

ALTER TABLE public.movies ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Public read movies" ON public.movies;
CREATE POLICY "Public read movies"
    ON public.movies FOR SELECT
    USING (TRUE);

DROP POLICY IF EXISTS "Admins manage movies" ON public.movies;
CREATE POLICY "Admins manage movies"
    ON public.movies FOR ALL
    USING (public.is_active_admin())
    WITH CHECK (public.is_active_admin());

CREATE TABLE IF NOT EXISTS public.seasons (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    movie_id UUID NOT NULL REFERENCES public.movies(id) ON DELETE CASCADE,
    season_number INTEGER NOT NULL,
    title TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (movie_id, season_number)
);

ALTER TABLE public.seasons ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Public read seasons" ON public.seasons;
CREATE POLICY "Public read seasons"
    ON public.seasons FOR SELECT USING (TRUE);

DROP POLICY IF EXISTS "Admins manage seasons" ON public.seasons;
CREATE POLICY "Admins manage seasons"
    ON public.seasons FOR ALL
    USING (public.is_active_admin())
    WITH CHECK (public.is_active_admin());

CREATE TABLE IF NOT EXISTS public.episodes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    season_id UUID NOT NULL REFERENCES public.seasons(id) ON DELETE CASCADE,
    episode_number INTEGER NOT NULL,
    title TEXT NOT NULL,
    description TEXT,
    video_url TEXT NOT NULL,
    duration_minutes INTEGER,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (season_id, episode_number)
);

ALTER TABLE public.episodes ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Public read episodes" ON public.episodes;
CREATE POLICY "Public read episodes"
    ON public.episodes FOR SELECT USING (TRUE);

DROP POLICY IF EXISTS "Admins manage episodes" ON public.episodes;
CREATE POLICY "Admins manage episodes"
    ON public.episodes FOR ALL
    USING (public.is_active_admin())
    WITH CHECK (public.is_active_admin());

-- ----------------------------------------------------------------------------
-- 4. Ads & Promotion System (Admin Management + Viewer App Delivery & Tracking)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.ads (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    title TEXT NOT NULL,
    description TEXT,
    advertiser_name TEXT,
    image_url TEXT,
    video_url TEXT,
    target_url TEXT,
    placement TEXT NOT NULL CHECK (placement IN (
        'home_banner',
        'in_feed_card',
        'sponsor_section',
        'pre_roll_video',
        'movie_detail_banner'
    )),
    skip_after_seconds INTEGER DEFAULT 5,
    starts_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ends_at TIMESTAMPTZ,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    priority INTEGER NOT NULL DEFAULT 0,
    impressions_count BIGINT NOT NULL DEFAULT 0,
    clicks_count BIGINT NOT NULL DEFAULT 0,
    revenue_amount NUMERIC(12, 2),
    currency TEXT DEFAULT 'IQD',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE public.ads ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Viewers read active scheduled ads" ON public.ads;
CREATE POLICY "Viewers read active scheduled ads"
    ON public.ads FOR SELECT
    USING (
        public.is_active_admin()
        OR (
            is_active = TRUE
            AND starts_at <= NOW()
            AND (ends_at IS NULL OR ends_at >= NOW())
        )
    );

DROP POLICY IF EXISTS "Admins manage ads" ON public.ads;
CREATE POLICY "Admins manage ads"
    ON public.ads FOR ALL
    USING (public.is_active_admin())
    WITH CHECK (public.is_active_admin());

CREATE TABLE IF NOT EXISTS public.ad_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ad_id UUID NOT NULL REFERENCES public.ads(id) ON DELETE CASCADE,
    user_id UUID REFERENCES auth.users(id) ON DELETE SET NULL,
    event_type TEXT NOT NULL CHECK (event_type IN ('impression', 'click')),
    placement TEXT,
    device_id TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE public.ad_events ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Admins read ad events" ON public.ad_events;
CREATE POLICY "Admins read ad events"
    ON public.ad_events FOR SELECT
    USING (public.is_active_admin());

DROP POLICY IF EXISTS "Authenticated or anon track via RPC" ON public.ad_events;
CREATE POLICY "Authenticated or anon track via RPC"
    ON public.ad_events FOR INSERT
    WITH CHECK (TRUE);

-- Viewer App API RPC: Get active ads for a placement
CREATE OR REPLACE FUNCTION public.get_active_ads(p_placement TEXT DEFAULT NULL)
RETURNS SETOF public.ads
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT *
    FROM public.ads
    WHERE is_active = TRUE
      AND starts_at <= NOW()
      AND (ends_at IS NULL OR ends_at >= NOW())
      AND (p_placement IS NULL OR placement = p_placement)
    ORDER BY priority DESC, created_at DESC;
$$;

-- Viewer App API RPC: Record real impression or click
CREATE OR REPLACE FUNCTION public.track_ad_event(
    p_ad_id UUID,
    p_event_type TEXT,
    p_placement TEXT DEFAULT NULL,
    p_device_id TEXT DEFAULT NULL
)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    IF p_event_type NOT IN ('impression', 'click') THEN
        RAISE EXCEPTION 'INVALID_EVENT_TYPE';
    END IF;

    INSERT INTO public.ad_events (ad_id, user_id, event_type, placement, device_id)
    VALUES (p_ad_id, auth.uid(), p_event_type, p_placement, p_device_id);

    IF p_event_type = 'impression' THEN
        UPDATE public.ads SET impressions_count = impressions_count + 1 WHERE id = p_ad_id;
    ELSIF p_event_type = 'click' THEN
        UPDATE public.ads SET clicks_count = clicks_count + 1 WHERE id = p_ad_id;
    END IF;
END;
$$;

-- ----------------------------------------------------------------------------
-- 5. Subscriptions & Plans
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.subscription_plans (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name TEXT NOT NULL,
    duration_days INTEGER NOT NULL CHECK (duration_days > 0),
    price NUMERIC(12, 2),
    currency TEXT DEFAULT 'IQD',
    max_devices INTEGER NOT NULL DEFAULT 2,
    max_quality TEXT NOT NULL DEFAULT '1080p',
    ad_free BOOLEAN NOT NULL DEFAULT TRUE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE public.subscription_plans ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Anyone reads active plans" ON public.subscription_plans;
CREATE POLICY "Anyone reads active plans"
    ON public.subscription_plans FOR SELECT
    USING (is_active = TRUE OR public.is_active_admin());

DROP POLICY IF EXISTS "Admins manage plans" ON public.subscription_plans;
CREATE POLICY "Admins manage plans"
    ON public.subscription_plans FOR ALL
    USING (public.is_active_admin())
    WITH CHECK (public.is_active_admin());

CREATE TABLE IF NOT EXISTS public.subscriptions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    plan_id UUID REFERENCES public.subscription_plans(id) ON DELETE SET NULL,
    plan_name TEXT NOT NULL,
    amount_paid NUMERIC(12, 2),
    currency TEXT DEFAULT 'IQD',
    starts_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    expires_at TIMESTAMPTZ NOT NULL,
    status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active', 'expired', 'cancelled')),
    created_by UUID REFERENCES auth.users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE public.subscriptions ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Users read own subscriptions or admin reads all" ON public.subscriptions;
CREATE POLICY "Users read own subscriptions or admin reads all"
    ON public.subscriptions FOR SELECT
    USING (auth.uid() = user_id OR public.is_active_admin());

DROP POLICY IF EXISTS "Admins manage subscriptions" ON public.subscriptions;
CREATE POLICY "Admins manage subscriptions"
    ON public.subscriptions FOR ALL
    USING (public.is_active_admin())
    WITH CHECK (public.is_active_admin());

-- ----------------------------------------------------------------------------
-- 6. Notifications, Security Audit Logs & Login History
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    title TEXT NOT NULL,
    body TEXT NOT NULL,
    category TEXT NOT NULL DEFAULT 'announcement' CHECK (category IN ('expiry', 'new_content', 'message', 'announcement')),
    target_user_id UUID REFERENCES auth.users(id) ON DELETE CASCADE,
    delivery_channel TEXT NOT NULL DEFAULT 'in_app_db',
    delivery_status TEXT NOT NULL DEFAULT 'queued',
    sent_by UUID REFERENCES auth.users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE public.notifications ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Users read own or broadcast notifications" ON public.notifications;
CREATE POLICY "Users read own or broadcast notifications"
    ON public.notifications FOR SELECT
    USING (target_user_id IS NULL OR target_user_id = auth.uid() OR public.is_active_admin());

DROP POLICY IF EXISTS "Admins create/manage notifications" ON public.notifications;
CREATE POLICY "Admins create/manage notifications"
    ON public.notifications FOR ALL
    USING (public.is_active_admin())
    WITH CHECK (public.is_active_admin());

CREATE TABLE IF NOT EXISTS public.admin_audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    admin_id UUID REFERENCES auth.users(id) ON DELETE SET NULL,
    admin_email TEXT,
    action TEXT NOT NULL,
    target_type TEXT,
    target_id TEXT,
    details TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE public.admin_audit_logs ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Admins read/insert audit logs" ON public.admin_audit_logs;
CREATE POLICY "Admins read/insert audit logs"
    ON public.admin_audit_logs FOR ALL
    USING (public.is_active_admin())
    WITH CHECK (public.is_active_admin());

CREATE TABLE IF NOT EXISTS public.login_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES auth.users(id) ON DELETE CASCADE,
    email TEXT,
    device_name TEXT,
    status TEXT NOT NULL DEFAULT 'success',
    reason TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE public.login_history ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Admins read login history" ON public.login_history;
CREATE POLICY "Admins read login history"
    ON public.login_history FOR SELECT
    USING (public.is_active_admin() OR auth.uid() = user_id);

DROP POLICY IF EXISTS "Insert login history" ON public.login_history;
CREATE POLICY "Insert login history"
    ON public.login_history FOR INSERT
    WITH CHECK (auth.uid() = user_id OR public.is_active_admin());

-- ----------------------------------------------------------------------------
-- 7. Storage Buckets (ad-media & posters)
-- ----------------------------------------------------------------------------
INSERT INTO storage.buckets (id, name, public)
VALUES ('ad-media', 'ad-media', TRUE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO storage.buckets (id, name, public)
VALUES ('posters', 'posters', TRUE)
ON CONFLICT (id) DO NOTHING;

DROP POLICY IF EXISTS "Public read ad-media and posters" ON storage.objects;
CREATE POLICY "Public read ad-media and posters"
    ON storage.objects FOR SELECT
    USING (bucket_id IN ('ad-media', 'posters'));

DROP POLICY IF EXISTS "Admins upload ad-media and posters" ON storage.objects;
CREATE POLICY "Admins upload ad-media and posters"
    ON storage.objects FOR INSERT
    WITH CHECK (bucket_id IN ('ad-media', 'posters') AND public.is_active_admin());

DROP POLICY IF EXISTS "Admins delete ad-media and posters" ON storage.objects;
CREATE POLICY "Admins delete ad-media and posters"
    ON storage.objects FOR DELETE
    USING (bucket_id IN ('ad-media', 'posters') AND public.is_active_admin());
