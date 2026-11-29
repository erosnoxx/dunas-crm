import { TableIcon } from "lucide-react"
import { Link } from "react-router"

import { cn } from "@/shared/lib/cn"
import { StatusChip } from "@/shared/ui/status-chip"

import { formatBRL } from "../money"
import { STATUS_LABEL } from "../services.messages"
import type { ServiceSummary } from "../services.service"

// As colunas da tabela na web: a linha e o cabeçalho usam a mesma grade (como o `ModelRow`).
const COLUMNS = "md:grid-cols-[2fr_2fr_1fr_auto]"
const OPEN = "text-body-sm font-semibold"

/** O cabeçalho da tabela (só na web), `label` em `text-muted`. */
function ServiceTableHeader() {
  return (
    <div
      aria-hidden="true"
      className={cn(
        "grid gap-4 border-b border-line px-4 py-3 text-label text-text-muted max-md:hidden",
        COLUMNS,
      )}
    >
      <span>Serviço</span>
      <span>Preço</span>
      <span>Situação</span>
      <span className={cn(OPEN, "invisible h-0")}>Abrir</span>
    </div>
  )
}

function Price({ service }: { service: ServiceSummary }) {
  if (service.pricingKind === "FLAT")
    return (
      <span className="text-number tabular-nums">{formatBRL(service.price ?? 0)}</span>
    )

  return (
    <span className="inline-flex items-center gap-1.5 text-body-sm font-semibold">
      <TableIcon aria-hidden="true" className="size-4 text-text-muted" />
      <span>
        Tabela<span className="max-md:hidden"> por equipamento</span>
        <span className="text-number tabular-nums text-text-muted">
          {" "}
          · {service.bandCount ?? 0} faixas
        </span>
      </span>
    </span>
  )
}

/**
 * Um serviço da lista: linha da tabela na web (serviço, preço, situação, "Abrir") e cartão no
 * celular (nome, preço e situação), pelo mesmo elemento, como o `ModelRow`. Link para `/servicos/:id`.
 */
function ServiceRow({ service }: { service: ServiceSummary }) {
  return (
    <li>
      <Link to={`/servicos/${service.id}`} className="block">
        <span
          className={cn(
            "grid grid-cols-[1fr_auto] items-center gap-x-2 border border-line bg-panel px-4 py-3.5 md:min-h-14 md:gap-4 md:border-0 md:border-b md:bg-transparent md:py-0",
            COLUMNS,
          )}
        >
          <span className="col-span-2 text-body font-semibold md:col-span-1 md:text-body-sm">
            {service.name}
          </span>
          <span className="mt-2 md:mt-0">
            <Price service={service} />
          </span>
          <span className="mt-2 justify-self-end md:mt-0 md:justify-self-start">
            {service.status === "ACTIVE" ? (
              <StatusChip tone="ok">{STATUS_LABEL.ACTIVE}</StatusChip>
            ) : (
              <StatusChip tone="off" shape="ring">
                {STATUS_LABEL.DEACTIVATED}
              </StatusChip>
            )}
          </span>
          <span className={cn(OPEN, "text-brand-text max-md:hidden")}>Abrir</span>
        </span>
      </Link>
    </li>
  )
}

export { ServiceRow, ServiceTableHeader }
