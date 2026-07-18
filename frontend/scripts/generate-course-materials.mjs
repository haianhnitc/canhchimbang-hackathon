import { readFile, writeFile } from "node:fs/promises";

const [source, destination] = process.argv.slice(2);

if (!source || !destination) {
  throw new Error("Usage: node generate-course-materials.mjs <source.json> <destination.json>");
}

const lessons = JSON.parse(await readFile(source, "utf8"));
const materials = lessons.map((lesson) => ({
  lessonTitle: lesson.lesson_title,
  sections: lesson.sections.map((section) => ({
    title: section.section_title,
    summary: section.summary ?? "",
    content: section.content ?? "",
    video: section.video ?? "",
    slide: section.slide ?? "",
  })),
}));

await writeFile(destination, `${JSON.stringify(materials, null, 2)}\n`);
