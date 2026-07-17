interface ClassCardProps {
  name: string;
  studentCount: number;
}

export default function ClassCard({ name, studentCount }: ClassCardProps) {
  return <article className="teacher-class-card"><h2>{name}</h2><p>{studentCount} học sinh</p></article>;
}
