// KALAR FLIX ADMIN - Supabase Edge Function: admin-users
// Author: DEADCODER
// Deploy: supabase functions deploy admin-users

import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "GET, POST, DELETE, OPTIONS",
};

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  try {
    const supabaseUrl = Deno.env.get("SUPABASE_URL")!;
    const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
    const anonKey = Deno.env.get("SUPABASE_ANON_KEY")!;

    const authHeader = req.headers.get("Authorization");
    if (!authHeader) {
      return new Response(JSON.stringify({ error: "Missing Authorization header" }), {
        status: 401,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    // Verify caller identity using caller JWT
    const callerClient = createClient(supabaseUrl, anonKey, {
      global: { headers: { Authorization: authHeader } },
    });
    const {
      data: { user: caller },
      error: authErr,
    } = await callerClient.auth.getUser();

    if (authErr || !caller) {
      return new Response(JSON.stringify({ error: "Unauthorized" }), {
        status: 401,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    // Privileged admin client (service_role NEVER leaves the Edge Function)
    const adminClient = createClient(supabaseUrl, serviceRoleKey);

    const { data: callerProfile } = await adminClient
      .from("profiles")
      .select("role, is_active")
      .eq("id", caller.id)
      .single();

    const allowedRoles = ["admin", "super_admin"];
    if (!callerProfile || !allowedRoles.includes(callerProfile.role) || !callerProfile.is_active) {
      return new Response(JSON.stringify({ error: "Forbidden: Active admin role required" }), {
        status: 403,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    if (req.method === "GET") {
      const { data: profiles, error: pErr } = await adminClient
        .from("profiles")
        .select("*")
        .order("created_at", { ascending: false });
      if (pErr) throw pErr;

      const { data: devices } = await adminClient
        .from("user_devices")
        .select("*");

      return new Response(JSON.stringify({ users: profiles ?? [], devices: devices ?? [] }), {
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const body = await req.json();
    const action = body.action as string;

    if (action === "create") {
      const { email, password, username, role = "user", expires_at, max_devices = 2, block_extra_devices = true } = body;
      const { data: created, error: createErr } = await adminClient.auth.admin.createUser({
        email,
        password,
        email_confirm: true,
        user_metadata: { username },
      });
      if (createErr) throw createErr;

      const userId = created.user.id;
      const { error: upsertErr } = await adminClient.from("profiles").upsert({
        id: userId,
        email,
        username,
        role,
        is_active: true,
        max_devices,
        block_extra_devices,
        expires_at: expires_at || null,
      });
      if (upsertErr) throw upsertErr;

      await adminClient.from("admin_audit_logs").insert({
        admin_id: caller.id,
        admin_email: caller.email,
        action: "create_user",
        target_type: "user",
        target_id: userId,
        details: `Created account ${email} (max_devices=${max_devices})`,
      });

      return new Response(JSON.stringify({ success: true, user_id: userId }), {
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    if (action === "update_user") {
      const { user_id, is_active, expires_at, max_devices, block_extra_devices, password, role } = body;
      const profileUpdate: Record<string, unknown> = { updated_at: new Date().toISOString() };
      if (typeof is_active === "boolean") profileUpdate.is_active = is_active;
      if (expires_at !== undefined) profileUpdate.expires_at = expires_at;
      if (typeof max_devices === "number") profileUpdate.max_devices = max_devices;
      if (typeof block_extra_devices === "boolean") profileUpdate.block_extra_devices = block_extra_devices;
      if (role) profileUpdate.role = role;

      const { error: updErr } = await adminClient.from("profiles").update(profileUpdate).eq("id", user_id);
      if (updErr) throw updErr;

      if (password) {
        const { error: pwdErr } = await adminClient.auth.admin.updateUserById(user_id, { password });
        if (pwdErr) throw pwdErr;
      }

      await adminClient.from("admin_audit_logs").insert({
        admin_id: caller.id,
        admin_email: caller.email,
        action: "update_user",
        target_type: "user",
        target_id: user_id,
        details: JSON.stringify(profileUpdate),
      });

      return new Response(JSON.stringify({ success: true }), {
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    if (action === "delete_user") {
      const { user_id } = body;
      const { error: delErr } = await adminClient.auth.admin.deleteUser(user_id);
      if (delErr) throw delErr;

      await adminClient.from("admin_audit_logs").insert({
        admin_id: caller.id,
        admin_email: caller.email,
        action: "delete_user",
        target_type: "user",
        target_id: user_id,
        details: `Deleted account ${user_id}`,
      });

      return new Response(JSON.stringify({ success: true }), {
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    if (action === "reset_devices") {
      const { user_id } = body;
      const { error: resetErr } = await adminClient.from("user_devices").delete().eq("user_id", user_id);
      if (resetErr) throw resetErr;

      await adminClient.from("admin_audit_logs").insert({
        admin_id: caller.id,
        admin_email: caller.email,
        action: "reset_devices",
        target_type: "user",
        target_id: user_id,
        details: "Reset all connected devices",
      });

      return new Response(JSON.stringify({ success: true }), {
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    if (action === "remove_device") {
      const { device_row_id, user_id } = body;
      const { error: remErr } = await adminClient.from("user_devices").delete().eq("id", device_row_id);
      if (remErr) throw remErr;

      await adminClient.from("admin_audit_logs").insert({
        admin_id: caller.id,
        admin_email: caller.email,
        action: "remove_device",
        target_type: "device",
        target_id: device_row_id,
        details: `Removed device from user ${user_id}`,
      });

      return new Response(JSON.stringify({ success: true }), {
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    return new Response(JSON.stringify({ error: `Unknown action: ${action}` }), {
      status: 400,
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });
  } catch (err) {
    return new Response(JSON.stringify({ error: String(err) }), {
      status: 500,
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });
  }
});
