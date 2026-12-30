import { corsHeaders, errorResponse, jsonResponse } from "../_shared/cors.ts";
import { requireUser } from "../_shared/auth.ts";

interface ReminderRequest {
  title: string;
  body: string;
  deep_link?: string;
}

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  const { user, supabase, error } = await requireUser(req);
  if (error || !user || !supabase) {
    return errorResponse(error ?? "Unauthorized", 401);
  }

  try {
    const payload = (await req.json()) as ReminderRequest;

    const { data: profile } = await supabase
      .from("profiles")
      .select("fcm_token")
      .eq("id", user.id)
      .single();

    await supabase.from("notifications").insert({
      user_id: user.id,
      title: payload.title,
      body: payload.body,
      type: "reminder",
      deep_link: payload.deep_link ?? "mockmate://schedule",
    });

    const fcmServerKey = Deno.env.get("FCM_ACCESS_TOKEN");
    const fcmProjectId = Deno.env.get("FIREBASE_PROJECT_ID");
    let pushDispatched = false;

    if (fcmServerKey && fcmProjectId && profile?.fcm_token) {
      const fcmRes = await fetch(
        `https://fcm.googleapis.com/v1/projects/${fcmProjectId}/messages:send`,
        {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
            Authorization: `Bearer ${fcmServerKey}`,
          },
          body: JSON.stringify({
            message: {
              token: profile.fcm_token,
              notification: { title: payload.title, body: payload.body },
              data: { deep_link: payload.deep_link ?? "mockmate://schedule" },
            },
          }),
        },
      );
      pushDispatched = fcmRes.ok;
    }

    return jsonResponse({ recorded: true, push_dispatched: pushDispatched });
  } catch (err) {
    return errorResponse(err instanceof Error ? err.message : "Failed to send reminder", 500);
  }
});
