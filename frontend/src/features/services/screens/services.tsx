import { InfoIcon, PlusIcon } from "lucide-react"
import * as React from "react"
import { Link } from "react-router"

import type { ApiError } from "@/shared/api/api-error"
import { cn } from "@/shared/lib/cn"
import { Alert } from "@/shared/ui/alert"
import { Button } from "@/shared/ui/button"
import { Input } from "@/shared/ui/input"
import { Label } from "@/shared/ui/label"
import { NativeSelect } from "@/shared/ui/native-select"
import { Spinner } from "@/shared/ui/spinner"

import { ServiceRow, ServiceTableHeader } from "../components/service-row"
import { useServices } from "../services.hooks"
import { errorMessage } from "../services.messages"
import type { StatusFilter } from "../services.service"

// shortcut: uma página de 100 serviços, sem paginação na tela (o mockup não a desenha); paginar
// se o catálogo de serviços passar disso.
const PAGE_SIZE = 100

type Filters = { text: string; status: StatusFilter }

const DEFAULT_FILTERS: Filters = { text: "", status: "ACTIVE" }

const STATUS_OPTIONS: [StatusFilter, string][] = [
  ["ACTIVE", "Ativos"],
  ["DEACTIVATED", "Desativados"],
  ["ALL", "Todos"],
]

const SCOPE: Record<StatusFilter, string> = {
  ACTIVE: " entre os serviços ativos",
  DEACTIVATED: " entre os serviços desativados",
  ALL: "",
}

/** Vazio e sem resultado (derivados: o mockup 1 só desenha a lista com serviços). */
function Empty({
  filters,
  canEdit,
  onClear,
}: {
  filters: Filters
  canEdit: boolean
  onClear: () => void
}) {
  const filtered = filters.text !== "" || filters.status !== "ACTIVE"
  const what = filters.text
    ? `Nenhum serviço bate com "${filters.text}"`
    : "Nenhum serviço bate com o filtro"
  const next = canEdit ? "Confira a busca ou cadastre o serviço." : "Confira a busca."
  const text = filtered
    ? `${what}${SCOPE[filters.status]}. ${next}`
    : `Ainda não há serviços ativos.${canEdit ? " Cadastre o primeiro." : ""}`

  return (
    <section
      aria-live="polite"
      className="mt-8 flex flex-col items-center gap-2.5 border border-line bg-panel px-4 py-6 text-center md:mt-0 md:border-0"
    >
      <h2 className="text-title">Nenhum serviço encontrado</h2>
      <p className="text-body-sm text-text-muted">{text}</p>
      {filtered && (
        <button
          type="button"
          onClick={onClear}
          className="inline-flex min-h-11 items-center justify-center px-3 text-body-sm font-semibold text-brand-text"
        >
          Limpar busca e filtro
        </button>
      )}
    </section>
  )
}

/** Erro, carregando, vazio ou as linhas (com o cabeçalho na web). */
function List({
  filters,
  canEdit,
  onClear,
}: {
  filters: Filters
  canEdit: boolean
  onClear: () => void
}) {
  const query = useServices({
    ...(filters.text && { text: filters.text }),
    status: filters.status,
    page: 0,
    size: PAGE_SIZE,
  })
  const failure = query.error as Partial<ApiError> | null
  const services = query.data?.content

  return (
    <>
      {failure && (
        <div className="md:p-5">
          <Alert tone="danger">{errorMessage(failure)}</Alert>
        </div>
      )}

      {!services && !failure && <Spinner />}

      {services && services.length === 0 && (
        <Empty filters={filters} canEdit={canEdit} onClear={onClear} />
      )}

      {services && services.length > 0 && (
        <>
          <ServiceTableHeader />
          <ul className="flex flex-col gap-3 md:gap-0">
            {services.map((service) => (
              <ServiceRow key={service.id} service={service} />
            ))}
          </ul>
        </>
      )}
    </>
  )
}

/**
 * Serviços, a lista (mockups 1 e 2). Todos os papéis consultam; "Novo serviço" só aparece para
 * quem edita (ADR-6): ao lado do título na web e fixo acima da barra inferior no celular. O
 * Técnico vê o aviso de que só consulta. No celular o título é o da barra da casca.
 */
function ServicesScreen({ canEdit }: { canEdit: boolean }) {
  const [filters, setFilters] = React.useState(DEFAULT_FILTERS)
  const id = React.useId()
  const label = "text-text-muted max-md:sr-only"

  return (
    <main
      className={cn(
        "flex flex-col gap-3 p-4 md:gap-5 md:p-8",
        // O botão fixo (72 px) fica sobre o fim da lista: a folga dele soma aos 16 px da página.
        canEdit && "max-md:pb-22",
      )}
    >
      <div className="flex items-center justify-between">
        <h1 className="text-display-lg max-md:sr-only">Serviços</h1>
        {canEdit && (
          <div className="max-md:fixed max-md:inset-x-0 max-md:bottom-16 max-md:z-10 max-md:bg-ground max-md:px-4 max-md:py-3 max-md:w-full">
            <Button
              size="lg"
              nativeButton={false}
              render={<Link to="/servicos/novo" />}
              role="link"
              className="w-full max-md:min-h-12 md:min-h-11 md:w-auto md:cut-sm md:px-5 md:text-body-sm md:font-semibold"
            >
              <PlusIcon aria-hidden="true" strokeWidth={2.5} className="size-4.5" />
              Novo serviço
            </Button>
          </div>
        )}
      </div>

      {!canEdit && (
        <p className="flex items-start gap-2 bg-chip-ok px-3 py-2.5 text-body-sm">
          <InfoIcon aria-hidden="true" className="mt-0.5 size-4.5 shrink-0" />
          Seu papel (Técnico) consulta os serviços. Quem cadastra e altera é o
          Administrador e o Comercial.
        </p>
      )}

      <div className="flex flex-col gap-3 md:flex-row md:items-end">
        <div className="flex flex-col gap-1.5 md:w-90">
          <Label htmlFor={`${id}-text`} className={label}>
            Buscar serviço
          </Label>
          <Input
            id={`${id}-text`}
            type="search"
            size="compact"
            value={filters.text}
            onChange={(event) => setFilters({ ...filters, text: event.target.value })}
            placeholder="Buscar serviço"
            className="h-11 md:bg-panel"
          />
        </div>
        <div className="flex flex-col gap-1.5 md:w-45">
          <Label htmlFor={`${id}-status`} className={label}>
            Situação
          </Label>
          <NativeSelect
            id={`${id}-status`}
            size="compact"
            value={filters.status}
            onChange={(event) =>
              setFilters({ ...filters, status: event.target.value as StatusFilter })
            }
            className="h-11 pl-2.5 text-body-sm md:bg-panel md:pl-3"
          >
            {STATUS_OPTIONS.map(([value, text]) => (
              <option key={value} value={value}>
                {text}
              </option>
            ))}
          </NativeSelect>
        </div>
      </div>

      <section
        aria-label="Lista de serviços"
        className="min-w-0 md:overflow-x-auto md:border md:border-line md:bg-panel"
      >
        <div className="md:min-w-140">
          <List
            filters={filters}
            canEdit={canEdit}
            onClear={() => setFilters(DEFAULT_FILTERS)}
          />
        </div>
      </section>
    </main>
  )
}

export { ServicesScreen }
