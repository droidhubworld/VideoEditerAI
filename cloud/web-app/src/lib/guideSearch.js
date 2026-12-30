// Guide ki khoj: Hindi, Hinglish ya English, kisi me bhi likho; thodi alag spelling bhi chale.
const plain = (s) => (s || "").toLowerCase().normalize("NFKD").replace(/[\u0300-\u036f\u093c\u200c\u200d]/g, "").replace(/\*\*/g, "");
/** Hinglish ki aam spelling ek jaisi: "aasmaan" = "asman", "roshnee" = "roshni", "dhoop" = "dhup". */
const loose = (s) => plain(s).replace(/ph/g, "f").replace(/w/g, "v").replace(/ee/g, "i").replace(/oo/g, "u").replace(/([a-z])\1+/g, "$1").replace(/([a-z])h\b/g, "$1");
const SMALL = new Set("ka ke ki ko se me mein par aur hai kaise kare karein karna the a an to of in on how do i का के की को से में पर और है कैसे करें करना".split(" "));

export function buildIndex(sections) {
  return sections.flatMap((sec) => sec.items.map((item) => {
    const names = [item.name], near = [item.words], far = [item.about, item.use, ...item.steps.map((x) => x.text)].flatMap((o) => Object.values(o));
    return { sec, item, name: loose(names.join(" ")), near: loose(near.join(" ")), far: loose(far.join(" ")) };
  }));
}

export function search(index, query) {
  const all = loose(query).split(/[\s,.?!]+/).filter(Boolean);
  const words = all.filter((w) => !SMALL.has(w)).length ? all.filter((w) => !SMALL.has(w)) : all;
  if (!words.length) return [];
  const hit = (text, w) => (text.split(/\s+/).some((x) => x === w) ? 3 : text.split(/\s+/).some((x) => x.startsWith(w)) ? 2 : w.length > 2 && text.includes(w) ? 1 : 0);
  return index.map((e) => {
    let score = 0;
    for (const w of words) { const s = hit(e.name, w) * 6 + hit(e.near, w) * 3 + hit(e.far, w); if (!s) return null; score += s; }
    return { ...e, score };
  }).filter(Boolean).sort((a, b) => b.score - a.score);
}
