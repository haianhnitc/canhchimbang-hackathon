import Image from "next/image";

export default function MascotIcon() {
  return (
    <Image
      className="block size-full rotate-[15deg] object-contain"
      src="/icon.webp"
      alt=""
      width={192}
      height={192}
      aria-hidden="true"
    />
  );
}
