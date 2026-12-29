/**
 * Mirrors CloudA2Repository.safeId() from the Android app byte-for-byte
 * so Arabic customer names (e.g. "د. أسامة العوض") produce identical,
 * valid Firestore document IDs across Android and Web.
 */
export async function safeId(raw: string, prefix: string): Promise<string> {
  const trimmed = raw.trim();
  const isPureSafeAscii =
    trimmed.length > 0 &&
    trimmed.length <= 120 &&
    /^[a-zA-Z0-9][a-zA-Z0-9_-]*$/.test(trimmed) &&
    !trimmed.startsWith("__") &&
    !trimmed.endsWith("__") &&
    trimmed !== "." &&
    trimmed !== "..";

  if (isPureSafeAscii) return trimmed;

  const encoder = new TextEncoder();
  const data = encoder.encode(trimmed);
  const hashBuffer = await crypto.subtle.digest("SHA-256", data);
  const bytes = new Uint8Array(hashBuffer).slice(0, 10);
  const hex = Array.from(bytes)
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
  return `${prefix}_${hex}`;
}

export function safeDisplayName(displayName?: string | null, email?: string | null): string {
  const fromName = (displayName ?? "").trim();
  if (fromName) return fromName.slice(0, 120);
  const fromEmail = (email ?? "").split("@")[0]?.trim() ?? "";
  if (fromEmail) return fromEmail.slice(0, 120);
  return "أدمن";
}
