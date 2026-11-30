export default function QuestionCode({ code }: { code: string }) {
  return <pre className="mb-0 mt-3 overflow-x-auto rounded-xl bg-[#1d1a3d] px-4 py-3 text-left font-mono text-xs leading-6 text-[#ffe08a] sm:text-sm"><code>{code}</code></pre>;
}
