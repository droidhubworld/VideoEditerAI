import React from "react";
import { useApp } from "./AppContext.jsx";
import editorImg from "../assets/app/phone-editor.webp";
import captionsImg from "../assets/app/phone-captions.webp";
import exportImg from "../assets/app/phone-export.webp";

/** Android app ki teen asli screen ek saath: editor, captions, export. */
export default function PhoneShots() {
  const { t } = useApp();
  return (
    <div className="phone-shots">
      {[editorImg, captionsImg, exportImg].map((src, i) => (
        <img key={src} src={src} alt={t.phoneShotsAlt[i]} width={640} height={1376} loading="lazy" decoding="async" />
      ))}
    </div>
  );
}
