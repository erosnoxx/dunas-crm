import { InfoIcon, PlusIcon } from "lucide-react"

import { cn } from "@/shared/lib/cn"
import { Checkbox } from "@/shared/ui/checkbox"
import { FieldError } from "@/shared/ui/field-error"

import { fromAbove } from "../pricing"
import { BandRow, type BandErrors, type BandValue } from "./band-row"
import { StaleNotice } from "./stale-notice"

/** O grupo como o formulário o guarda: os textos digitados, em vírgula; `null` é "sem faixa aberta". */
export type GroupValue = {
  typeId: string
  unit: string
  bands: BandValue[]
  openBandPrice: string | null
}

export type GroupErrors = {
  group?: string
  bands?: (BandErrors | undefined)[]
  openBandPrice?: string
}

type Props = {
  group: GroupValue
  typeName: string
  characteristicName: string
  /** A unidade atual do tipo: a do cabeçalho e a das faixas novas. */
  unitSymbol: string
  /** Em que unidade as faixas gravadas foram digitadas; só quando `stale`. */
  bandUnitSymbol?: string
  stale?: boolean
  readOnly?: boolean
  errors?: GroupErrors
  onChange?: (group: GroupValue) => void
  onRemove?: () => void
  onRedo?: () => void
}

/** Baixa a inicial no meio da frase, mas deixa a sigla ("BTUs") como está. */
const inSentence = (text: string) =>
  /^[A-ZÀ-Ý][a-zà-ÿ]/.test(text) ? text.charAt(0).toLowerCase() + text.slice(1) : text

const LINK = "inline-flex min-h-11 items-center gap-1.5 text-body-sm font-semibold"

/**
 * Um tipo de equipamento da tabela (mockups 3 e 4): cabeçalho, as faixas, "Adicionar faixa", a
 * faixa aberta e o aviso do que fica sem preço. Desatualizado (`stale`), mostra o aviso e as
 * faixas antigas somente leitura, na unidade antiga, até "Refazer faixas".
 */
function PriceGroup({
  group,
  typeName,
  characteristicName,
  unitSymbol,
  bandUnitSymbol = unitSymbol,
  stale = false,
  readOnly = false,
  errors,
  onChange,
  onRemove,
  onRedo,
}: Props) {
  const frozen = readOnly || stale
  const lastLimit = group.bands.at(-1)?.upperLimit ?? ""
  const hasOpen = group.openBandPrice !== null
  const update = (patch: Partial<GroupValue>) => onChange?.({ ...group, ...patch })

  const bands = (
    <ul>
      {group.bands.map((band, index) => (
        <BandRow
          key={index}
          index={index}
          fromAbove={fromAbove(group.bands, index)}
          unitSymbol={bandUnitSymbol}
          value={band}
          errors={errors?.bands?.[index]}
          readOnly={frozen}
          legacy={stale}
          onChange={(next) =>
            update({ bands: group.bands.map((item, i) => (i === index ? next : item)) })
          }
          onRemove={() => update({ bands: group.bands.filter((_, i) => i !== index) })}
        />
      ))}
      {hasOpen && !stale && (
        <BandRow
          open
          index={group.bands.length}
          fromAbove={lastLimit || null}
          unitSymbol={unitSymbol}
          value={{ upperLimit: "", price: group.openBandPrice ?? "" }}
          errors={{ price: errors?.openBandPrice }}
          readOnly={readOnly}
          onChange={(next) => update({ openBandPrice: next.price })}
        />
      )}
    </ul>
  )

  return (
    <section
      aria-label={typeName}
      className={cn(
        "flex flex-col border bg-panel md:bg-nav",
        stale ? "border-danger" : "border-line",
      )}
    >
      <div className="flex items-center justify-between border-b border-line px-4 py-3">
        <div>
          <h3 className="font-display text-xl leading-6 font-semibold">{typeName}</h3>
          <span className="text-label font-normal text-text-muted">
            Faixas pela {inSentence(characteristicName)}, em {unitSymbol}
          </span>
        </div>
        {!readOnly && (
          <button
            type="button"
            onClick={onRemove}
            className={cn(LINK, "text-danger-text max-md:hidden")}
          >
            Remover tipo
          </button>
        )}
      </div>

      <div
        aria-hidden="true"
        className="grid grid-cols-[200px_220px_220px_44px] gap-3 border-b border-line px-4 py-2 text-label text-text-muted max-md:hidden"
      >
        <span>Faixa</span>
        <span>Limite (incluso)</span>
        <span>Preço</span>
        <span />
      </div>

      {stale ? (
        <StaleNotice
          oldUnit={bandUnitSymbol}
          newUnit={unitSymbol}
          onRedo={readOnly || !onRedo ? undefined : onRedo}
        >
          {bands}
        </StaleNotice>
      ) : (
        bands
      )}

      {errors?.group && (
        <div className="px-4 pt-3">
          <FieldError id={`group-${group.typeId}-error`}>{errors.group}</FieldError>
        </div>
      )}

      {!frozen && (
        <div className="flex flex-wrap items-center justify-between px-4 pt-1 pb-2">
          <button
            type="button"
            onClick={() =>
              update({ bands: [...group.bands, { upperLimit: "", price: "" }] })
            }
            className={cn(LINK, "text-brand-text")}
          >
            <PlusIcon aria-hidden="true" className="size-4" />
            Adicionar faixa
          </button>
          <Checkbox
            label="Faixa aberta, acima do último limite"
            checked={hasOpen}
            onChange={(event) =>
              update({ openBandPrice: event.target.checked ? "" : null })
            }
          />
        </div>
      )}

      {!frozen && !hasOpen && lastLimit && (
        <p className="flex items-start gap-2 px-4 pb-3 text-caption font-normal text-text-muted">
          <InfoIcon aria-hidden="true" className="mt-0.5 size-3.5 shrink-0" />
          Sem faixa aberta, um {inSentence(typeName)} acima de {lastLimit} {unitSymbol}{" "}
          fica sem preço automático.
          <span className="max-md:hidden"> O orçamento aceita o preço digitado.</span>
        </p>
      )}
    </section>
  )
}

export { PriceGroup }
