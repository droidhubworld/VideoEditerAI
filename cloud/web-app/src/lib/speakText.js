/** Page ki likhai ko bolne layak: nishaan ki jagah shabd, lambi baat chhote tukdon me. */
const SAY = {
  hi: { "→": ", फिर ", "%": " प्रतिशत", "°": " डिग्री", "=": " मतलब ", "&": " और ", "＋": " प्लस ", "−": " माइनस ", "▶": " play बटन ", "◀": " पीछे वाला बटन ", "✕": " बंद करने वाला बटन ", "↶": " undo बटन ", "↷": " redo बटन ", "✂": " split बटन ", "◆": " keyframe ", "◇": " keyframe बटन ", "⋮": " तीन बिंदु वाला menu ", "⛶": " पूरी screen बटन ", "🗑": " delete बटन ", "🔖": " पसंदीदा बटन ", "🔍": " खोज बटन ", "↺": " reset बटन ", "⧓": " जोड़ वाला बटन " },
  en: { "→": ", then ", "%": " percent", "°": " degrees", "=": " means ", "&": " and ", "＋": " plus ", "−": " minus ", "▶": " play button ", "◀": " back button ", "✕": " close button ", "↶": " undo button ", "↷": " redo button ", "✂": " split button ", "◆": " keyframe ", "◇": " keyframe button ", "⋮": " three dot menu ", "⛶": " full screen button ", "🗑": " delete button ", "🔖": " bookmark button ", "🔍": " search button ", "↺": " reset button ", "⧓": " joint button " },
};
const MAX = 170;   // kuchh browser lamba tukda beech me chhod dete hain

export function plain(text, lang) {
  let s = text.replace(/\*\*/g, "");
  for (const [k, v] of Object.entries(SAY[lang])) s = s.split(k).join(v);
  s = s.replace(/(\d)\s*:\s*(\d)/g, lang === "hi" ? "$1 बाय $2" : "$1 by $2").replace(/#(\d)/g, "$1").replace(/\s\/\s|\//g, lang === "hi" ? " या " : " or ");
  return s.replace(/[\p{Extended_Pictographic}\u200d\ufe0f]/gu, " ").replace(/\s+([,.।;:?!])/g, "$1").replace(/([,:;.।])\s*,/g, "$1").replace(/\s+/g, " ").trim();
}

/** Vaakya par todo; vaakya bhi lamba ho to alpviraam ya khali jagah par. Koi shabd nahi chhootta. */
export function pieces(text) {
  const out = [];
  for (let s of text.split(/(?<=[।.?!])\s+|\n+/)) {
    s = s.trim();
    while (s.length > MAX) { const head = s.slice(0, MAX); let k = Math.max(head.lastIndexOf(", "), head.lastIndexOf("; ")) + 1; if (k < 60) k = head.lastIndexOf(" "); if (k < 1) k = MAX; out.push(s.slice(0, k).trim()); s = s.slice(k).trim(); }
    if (s) out.push(s);
  }
  return out;
}
