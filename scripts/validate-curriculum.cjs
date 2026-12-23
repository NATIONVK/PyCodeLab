const fs = require("node:fs");

const file = "app/src/main/assets/curriculum/curriculum.json";
const curriculum = JSON.parse(fs.readFileSync(file, "utf8"));
const errors = [];
const ids = new Set();

if (!Array.isArray(curriculum.levels) || curriculum.levels.length !== 10) {
  errors.push("Curriculum must contain exactly 10 levels.");
}

for (const level of curriculum.levels ?? []) {
  if (!level.id || !level.title?.en || !level.title?.bn || !Array.isArray(level.lessons)) {
    errors.push(`Invalid level metadata: ${level.id ?? "unknown"}`);
    continue;
  }

  for (const lesson of level.lessons) {
    const label = lesson.id ?? "unknown lesson";
    if (!lesson.id || ids.has(lesson.id)) errors.push(`Missing or duplicate lesson id: ${label}`);
    ids.add(lesson.id);

    for (const field of ["title", "definition", "explanation", "realWorld"]) {
      if (!lesson[field]?.en?.trim() || !lesson[field]?.bn?.trim()) {
        errors.push(`${label}: missing bilingual ${field}`);
      }
    }

    for (const field of ["syntax", "example", "expectedOutput", "topic"]) {
      if (typeof lesson[field] !== "string" || !lesson[field].trim()) {
        errors.push(`${label}: missing ${field}`);
      }
    }

    if (!Array.isArray(lesson.mistakes) || lesson.mistakes.length === 0) {
      errors.push(`${label}: mistakes must not be empty`);
    }
    if (!lesson.exercise?.prompt?.en || !lesson.exercise?.prompt?.bn ||
        !lesson.exercise?.starterCode || !lesson.exercise?.solution) {
      errors.push(`${label}: incomplete exercise`);
    }

    const quiz = lesson.quiz;
    if (!quiz?.question?.en || !quiz?.question?.bn ||
        !Array.isArray(quiz.options) || quiz.options.length < 2 ||
        !Number.isInteger(quiz.correctIndex) ||
        quiz.correctIndex < 0 || quiz.correctIndex >= quiz.options.length ||
        !quiz.explanation?.en || !quiz.explanation?.bn) {
      errors.push(`${label}: invalid quiz structure`);
    } else if (quiz.options.some(option => !option?.en || !option?.bn)) {
      errors.push(`${label}: quiz options must be bilingual`);
    }

    if (lesson.keyPoints && lesson.keyPoints.some(point => !point?.en || !point?.bn)) {
      errors.push(`${label}: key points must be bilingual`);
    }

    if (level.number <= 8 && (!Array.isArray(lesson.lineByLine) || lesson.lineByLine.length === 0)) {
      errors.push(`${label}: existing lesson needs line-by-line explanations`);
    }
    if (lesson.lineByLine && lesson.lineByLine.some(line => typeof line?.code !== "string" || !line?.explanation?.en || !line?.explanation?.bn)) {
      errors.push(`${label}: invalid line-by-line explanation`);
    }
    if (level.number >= 9) {
      if (!Array.isArray(lesson.requiredConcepts) || lesson.requiredConcepts.length === 0) {
        errors.push(`${label}: missing required Python concepts`);
      }
      if (!Array.isArray(lesson.developmentSteps) || lesson.developmentSteps.length < 3 || lesson.developmentSteps.some(step => !step?.en || !step?.bn)) {
        errors.push(`${label}: incomplete guided development steps`);
      }
      if (!Array.isArray(lesson.practiceChallenges) || lesson.practiceChallenges.length < 2) {
        errors.push(`${label}: missing project challenges`);
      }
    }
  }
}

if (errors.length) {
  console.error(errors.join("\n"));
  process.exit(1);
}

console.log(`Curriculum valid: ${curriculum.levels.length} levels, ${ids.size} lessons.`);
