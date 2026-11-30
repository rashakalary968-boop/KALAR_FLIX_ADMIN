// KALAR FLIX ADMIN - Supabase Edge Function: send-notification
// Author: DEADCODER
// Dispatches real push notifications via OneSignal or FCM if configured in Supabase Secrets,
// and updates delivery_status on public.notifications.

import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  try {
    const supabaseUrl = Deno.env.get("SUPABASE_URL")!;
    const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
    const anonKey = Deno.env.get("SUPABASE_ANON_KEY")!;
    const oneSignalAppId = Deno.env.get("ONESIGNAL_APP_ID");
    const oneSignalKey = Deno.env.get("ONESIGNAL_REST_KEY");

    const authHeader = req.headers.get("Authorization");
    if (!authHeader) {
      return new Response(JSON.stringify({ error: "Missing Authorization" }), { status: 401, headers: corsHeaders });
    }

    const callerClient = createClient(supabaseUrl, anonKey, {
      global: { headers: { Authorization: authHeader } },
    });
    const { data: { user: caller } } = await callerClient.auth.getUser();
    if (!caller) {
      return new Response(JSON.stringify({ error: "Unauthorized" }), { status: 401, headers: corsHeaders });
    }

    const adminClient = createClient(supabaseUrl, serviceRoleKey);
    const { data: profile } = await adminClient
      .from("profiles")
      .select("role, is_active")
      .eq("id", caller.id)
      .single();

    if (!profile || !["admin", "super_admin"].includes(profile.role) || !profile.is_active) {
      return new Response(JSON.stringify({ error: "Forbidden" }), { status: 403, headers: corsHeaders });
    }

    const { notification_id, title, body, target_user_id } = await req.json();

    let channel = "in_app_db";
    let status = "delivered_to_db";

    if (oneSignalAppId && oneSignalKey) {
      const payload: Record<string, unknown> = {
        app_id: oneSignalAppId,
        headings: { en: title },
        contents: { en: body },
      };
      if (target_user_id) {
        payload.include_aliases = { external_id: [target_user_id] };
        payload.target_channel = "push";
      } else {
        payload.included_segments = ["All"];
      }

      const osRes = await fetch("https://onesignal.com/api/v1/notifications", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Authorization: `Key ${oneSignalKey}`,
        },
        body: JSON.stringify(payload),
      });

      channel = "onesignal_push";
      status = osRes.ok ? "sent" : `push_error_${osRes.status}`;
    }

    if (notification_id) {
      await adminClient
        .from("notifications")
        .update({ delivery_channel: channel, delivery_status: status })
        .eq("id", notification_id);
    }

    return new Response(JSON.stringify({ success: true, channel, status }), {
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });
  } catch (err) {
    return new Response(JSON.stringify({ error: String(err) }), {
      status: 500,
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });
  }
});
