import { cn } from "@/shared/lib/cn"

import type { PricingKind } from "../services.service"

const OPTIONS: { value: PricingKind; label: string; short: string }[] = [
  { value: "FLAT", label: "Preço único", short: "Preço único" },
  { value: "TABLE", label: "Tabela por equipamento", short: "Tabela" },
]

type Props = {
  value: PricingKind
  onChange: (value: PricingKind) => void
  disabled?: boolean
}

/** O segmentado "Preço único / Tabela" (mockups 3 a 5): dois botões de 44 px, o escolhido com `aria-pressed`. */
function PricingModeToggle({ value, onChange, disabled }: Props) {
  return (
    <div
      role="group"
      aria-label="Como o preço é definido"
      className="grid grid-cols-2 border border-line-strong md:w-110"
    >
      {OPTIONS.map((option) => (
        <button
          key={option.value}
          type="button"
          aria-pressed={value === option.value}
          // O texto curto do celular está contido no nome completo (rótulo no nome acessível).
          aria-label={option.label}
          disabled={disabled}
          onClick={() => onChange(option.value)}
          className={cn(
            "flex h-11 items-center justify-center text-body-sm font-semibold disabled:cursor-not-allowed",
            value === option.value ? "bg-chip-ok text-text" : "text-text-muted",
          )}
        >
          <span className="md:hidden">{option.short}</span>
          <span className="max-md:hidden">{option.label}</span>
        </button>
      ))}
    </div>
  )
}

export { PricingModeToggle }
