/** Sab jaanchne walon ka ek haal. Maalik ka faisla usse pehle ke saare nateeje dhak deta hai; uske baad wale me sabse gambheer dikhe. */
const HEAVY = ["bad", "change", "retest", "ok"];
export function merged(own, marks) {
  const cut = own?.status ? own.at || 0 : 0; const late = marks.filter((m) => m.at > cut).map((m) => m.status);
  if (!late.length) return own?.status || "";
  if (own?.status && own.status !== "retest") late.push(own.status);
  return HEAVY.find((s) => late.includes(s)) || "";
}
/** Ek user ko dikhne wala haal: uska apna, ya maalik ne baad me "dobara" kaha ho to wo. */
export const forUser = (own, mark) => (own?.status === "retest" && own.at > (mark?.at || 0) ? "retest" : mark?.status || "");
