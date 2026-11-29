import { TriangleAlertIcon } from "lucide-react"
import type { ReactNode } from "react"

import { Button } from "@/shared/ui/button"

type Props = {
  oldUnit: string
  newUnit: string
  /** Sem ela (somente leitura) a ação não aparece. */
  onRedo?: () => void
  /** As faixas antigas, somente leitura: ficam entre o aviso e a ação (mockup 4). */
  children?: ReactNode
}

/** O aviso "Tabela desatualizada" (ADR-8, mockup 4): alerta com ícone e texto, as faixas antigas e "Refazer faixas". */
function StaleNotice({ oldUnit, newUnit, onRedo, children }: Props) {
  return (
    <>
      <div
        role="alert"
        className="flex items-start gap-2.5 border-b border-danger px-4 py-3 text-body-sm text-danger-text"
      >
        <TriangleAlertIcon
          aria-hidden="true"
          className="mt-0.5 size-4.5 shrink-0 text-danger"
        />
        <p>
          <b className="font-semibold">Tabela desatualizada.</b> A unidade do tipo mudou
          de {oldUnit} para {newUnit}, e as faixas abaixo foram feitas em {oldUnit}. Este
          tipo fica sem preço até você refazer as faixas.
        </p>
      </div>
      {children}
      {onRedo && (
        <div className="px-4 py-3">
          <Button
            variant="outline"
            size="lg"
            className="w-full md:w-auto"
            onClick={onRedo}
          >
            Refazer faixas em {newUnit}
          </Button>
        </div>
      )}
    </>
  )
}

export { StaleNotice }
