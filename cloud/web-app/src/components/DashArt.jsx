import React from "react";

/* Dashboard ke dabbon ke chitra: sab yahin bane, sapaat aakar. Har ek 200 x 120, daayen-neeche tika. */
const K = "#17141c", P = "#fffaf0";
const ART = {
  users: <>
    {[[52, 84, 27, "#ff7d6b", "#5b2b20"], [146, 82, 29, "#6a4bd6", "#2c1a12"], [98, 74, 35, "#ffd60a", "#3a2017"]].map(([x, y, r, shirt, hair], i) => <g key={i}>
      <path d={`M${x - r * 1.25} 122 a${r * 1.25} ${r * 1.15} 0 0 1 ${r * 2.5} 0z`} fill={shirt} /><circle cx={x} cy={y - r * 0.5} r={r * 0.68} fill={["#d99a6c", "#f0bd93", "#a86a42"][i]} />
      <path d={`M${x - r * 0.72} ${y - r * 0.5} a${r * 0.72} ${r * 0.76} 0 0 1 ${r * 1.44} 0 q${-r * 0.5} ${-r * 0.34} ${-r * 0.8} ${-r * 0.3} q${-r * 0.4} 0 ${-r * 0.64} ${r * 0.3}z`} fill={hair} />
      <circle cx={x - r * 0.24} cy={y - r * 0.44} r="2.3" fill={K} /><circle cx={x + r * 0.24} cy={y - r * 0.44} r="2.3" fill={K} /><path d={`M${x - r * 0.22} ${y - r * 0.18} q${r * 0.22} ${r * 0.2} ${r * 0.44} 0`} stroke={K} strokeWidth="2.2" fill="none" strokeLinecap="round" /></g>)}
  </>,
  guide: <>
    <circle cx="112" cy="70" r="62" fill="#ffec7a" /><rect x="78" y="10" width="68" height="126" rx="12" fill={K} /><rect x="84" y="17" width="56" height="112" rx="7" fill="#4d8df0" />
    <circle cx="121" cy="41" r="10" fill="#fff3a6" /><path d="M84 78 l17 -22 14 16 10 -11 15 19 v14 h-56z" fill="#2f5fc4" /><path d="M84 84 q26 -12 56 0 v14 h-56z" fill="#3fb27f" /><rect x="84" y="96" width="56" height="33" fill="#2a2733" />
    {[0, 1, 2, 3].map((i) => <circle key={i} cx={93 + i * 13} cy="109" r="4.6" fill={i === 2 ? "#ffd60a" : "#6d6880"} />)}
    <circle cx="119" cy="109" r="12" fill="none" stroke="#ff5f4a" strokeWidth="4" className="da-ring" /><path d="M121 113 l22 9 -9 3.5 -3.5 9z" fill={P} stroke={K} strokeWidth="2.4" strokeLinejoin="round" />
    <path d="M30 40 l5 11 11 5 -11 5 -5 11 -5 -11 -11 -5 11 -5z M172 22 l4 8 8 4 -8 4 -4 8 -4 -8 -8 -4 8 -4z" fill={P} />
  </>,
  wire: <>
    <rect x="34" y="16" width="136" height="118" rx="9" fill={P} /><path d="M34 34 v-9 a9 9 0 0 1 9 -9 h118 a9 9 0 0 1 9 9 v9z" fill="#5b35b8" />{[46, 56, 66].map((x) => <circle key={x} cx={x} cy="25" r="3" fill={P} />)}
    <rect x="44" y="43" width="32" height="72" rx="3" fill="#d6c6ff" /><rect x="84" y="43" width="76" height="42" rx="3" fill="#ffb648" /><path d="M84 85 l24 -26 17 17 11 -10 24 19z" fill="#e2703a" /><circle cx="146" cy="54" r="5.5" fill={P} />
    <path d="M85 96 h74 M85 106 h52" stroke="#a78bfa" strokeWidth="5" strokeLinecap="round" /><path d="M150 116 l28 -42 11 8 -28 42 -14 5z" fill="#ff7d6b" stroke={K} strokeWidth="2.6" strokeLinejoin="round" /><path d="M150 116 l11 8 -14 5z" fill={K} />
  </>,
  bugs: <>
    <ellipse cx="110" cy="124" rx="62" ry="7" fill="#c4483d" /><g stroke={K} strokeWidth="5.5" strokeLinecap="round" fill="none"><path d="M76 68 l-24 -13 M70 86 h-28 M76 103 l-22 14 M144 68 l24 -13 M150 86 h28 M144 103 l22 14 M100 34 q-3 -17 -17 -19 M120 34 q3 -17 17 -19" /></g>
    <ellipse cx="110" cy="85" rx="39" ry="38" fill="#ffd60a" /><path d="M110 47 v76" stroke={K} strokeWidth="4" /><path d="M85 56 a27 23 0 0 1 50 0 q-25 13 -50 0z" fill={K} /><circle cx="101" cy="49" r="4.4" fill={P} /><circle cx="119" cy="49" r="4.4" fill={P} />
    {[[90, 78, 6.5], [94, 102, 7.5], [130, 78, 6.5], [126, 102, 7.5]].map(([x, y, r]) => <circle key={x + "" + y} cx={x} cy={y} r={r} fill={K} />)}
  </>,
  logs: <>
    <rect x="26" y="26" width="152" height="112" rx="14" fill="#12305c" /><circle cx="46" cy="45" r="7" fill="#ff5f4a" className="da-blink" /><path d="M60 45 h28" stroke={P} strokeWidth="6" strokeLinecap="round" />
    {[14, 26, 42, 22, 50, 34, 58, 28, 44, 18, 36, 24, 12].map((h, i) => <rect key={i} x={40 + i * 10} y={91 - h / 2} width="6" height={h} rx="3" fill={["#ffd60a", "#5fe0c0", "#ff9a8f"][i % 3]} />)}
  </>,
  test: <>
    <rect x="60" y="18" width="92" height="118" rx="9" fill={P} transform="rotate(5 106 77)" /><rect x="86" y="10" width="44" height="18" rx="6" fill="#0f6b4c" transform="rotate(5 106 77)" />
    {[46, 70, 94].map((y, i) => <g key={y} transform="rotate(5 106 77)"><rect x="71" y={y - 9} width="18" height="18" rx="5" fill={i < 2 ? "#17a673" : "#d4e8de"} />{i < 2 && <path d={`M75 ${y} l4 4.5 7 -9`} stroke={P} strokeWidth="3.4" fill="none" strokeLinecap="round" strokeLinejoin="round" />}<path d={`M98 ${y} h${[42, 32, 38][i]}`} stroke="#9fc9b6" strokeWidth="6" strokeLinecap="round" /></g>)}
    <circle cx="156" cy="92" r="21" fill="#cdf3ff" stroke={K} strokeWidth="5" /><path d="M171 108 l17 19" stroke={K} strokeWidth="9" strokeLinecap="round" />
  </>,
  ads: <>
    <path d="M62 66 l74 -38 v88 l-74 -32z" fill="#ff5f4a" /><rect x="40" y="59" width="32" height="32" rx="8" fill={P} /><path d="M56 91 l9 34 h16 l-9 -34z" fill={K} /><ellipse cx="137" cy="72" rx="12" ry="45" fill="#8f2317" /><ellipse cx="139" cy="72" rx="6" ry="22" fill="#ffd60a" />
    <path d="M160 72 h24 M156 46 l19 -13 M156 98 l19 13" stroke={K} strokeWidth="6" strokeLinecap="round" />
  </>,
};
export default function DashArt({ name }) { return <svg viewBox="0 0 200 120" aria-hidden="true" focusable="false">{ART[name]}</svg>; }
