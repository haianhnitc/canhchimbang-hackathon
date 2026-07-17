import type { CourseArtKind } from "@/src/types/student";

export default function CourseArtwork({ kind, compact = false }: { kind: CourseArtKind; compact?: boolean }) {
  return (
    <div className={`course-art art-${kind} ${compact ? "compact" : ""}`}>
      <span className="art-orbit" />
      {kind === "news" && <NewsArt />}
      {kind === "health" && <HealthArt />}
      {kind === "education" && <EducationArt />}
    </div>
  );
}

function NewsArt() {
  return <svg viewBox="0 0 260 190" role="img" aria-label="Biểu tượng báo chí số"><defs><linearGradient id="newsGradient" x1="0" y1="0" x2="1" y2="1"><stop stopColor="#a8b5ff"/><stop offset=".48" stopColor="#6459ec"/><stop offset="1" stopColor="#3426bc"/></linearGradient></defs><g className="float-shape"><rect x="62" y="23" width="137" height="145" rx="24" fill="url(#newsGradient)" transform="rotate(5 130 95)"/><rect x="54" y="18" width="132" height="142" rx="23" fill="#f3f3ff" stroke="#a9a7ff" strokeWidth="3"/><text x="76" y="59" fill="#6556e9" fontSize="25" fontWeight="800">NEWS</text><rect x="75" y="75" width="50" height="43" rx="9" fill="#8179f5"/><rect x="135" y="77" width="31" height="7" rx="4" fill="#bab8f5"/><rect x="135" y="93" width="35" height="7" rx="4" fill="#cbc9f7"/><rect x="75" y="129" width="96" height="8" rx="4" fill="#d0cef8"/></g></svg>;
}

function HealthArt() {
  return <svg viewBox="0 0 260 190" role="img" aria-label="Biểu tượng y tế số"><g className="float-shape"><rect x="73" y="37" width="105" height="120" rx="20" fill="#eeeefe" stroke="#9a98fa" strokeWidth="3"/><rect x="112" y="60" width="27" height="70" rx="7" fill="#6d5bf2"/><rect x="91" y="81" width="69" height="28" rx="7" fill="#6d5bf2"/><path d="M181 67c42 7 38 84-3 83-27-1-25-33-8-46" fill="none" stroke="#5545d6" strokeWidth="7" strokeLinecap="round"/><circle cx="169" cy="98" r="10" fill="#a6a2ff"/></g></svg>;
}

function EducationArt() {
  return <svg viewBox="0 0 260 190" role="img" aria-label="Biểu tượng giáo dục số"><g className="float-shape"><ellipse cx="130" cy="143" rx="77" ry="24" fill="#cac8ff"/><ellipse cx="130" cy="134" rx="59" ry="19" fill="#5b4be3"/><path d="M128 47c-21-15-47-15-61-8v79c18-6 42-1 61 14Z" fill="#f2f1ff" stroke="#6152e9" strokeWidth="5"/><path d="M132 47c21-15 47-15 61-8v79c-18-6-42-1-61 14Z" fill="#fff" stroke="#6152e9" strokeWidth="5"/><path d="M82 62h30M82 76h32M148 62h30M148 76h31" stroke="#aaa5f5" strokeWidth="5" strokeLinecap="round"/></g></svg>;
}
