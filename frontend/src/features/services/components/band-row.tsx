import { XIcon } from "lucide-react"

import { FieldError } from "@/shared/ui/field-error"
import { Input } from "@/shared/ui/input"

export type BandValue = { upperLimit: string; price: string }
export type BandErrors = { upperLimit?: string; price?: string }

type Props = {
  /** A posição da faixa, de 0; a legenda mostra de 1. */
  index: number
  /** O limite da faixa anterior (`fromAbove`), ou nulo na primeira. */
  fromAbove: string | null
  unitSymbol: string
  value: BandValue
  errors?: BandErrors
  readOnly?: boolean
  /** A faixa aberta: sem limite (campo desabilitado), só o preço, sem "Remover". */
  open?: boolean
  /** As faixas gravadas numa unidade que o tipo já não usa (ADR-8): a legenda do celular diz "unidade antiga". */
  legacy?: boolean
  onChange?: (value: BandValue) => void
  onRemove?: () => void
}

/**
 * Uma faixa da tabela (mockups 3 e 4): na web, uma linha de quatro colunas (legenda, limite
 * com a unidade, preço com "R$" e o X); no celular, a legenda "Faixa N · acima de X" sobre
 * limite e preço lado a lado, e "Remover faixa". Os mesmos campos nos dois tamanhos.
 */
function BandRow({
  index,
  fromAbove,
  unitSymbol,
  value,
  errors,
  readOnly = false,
  open = false,
  legacy = false,
  onChange,
  onRemove,
}: Props) {
  const n = index + 1
  const bold = (text: string | null) => (
    <b className="font-display font-semibold tabular-nums text-text">{text}</b>
  )
  const limitId = `band-${index}-limit`
  const priceId = `band-${index}-price`
  const limitLabel = open
    ? "Faixa aberta, sem limite"
    : `Limite da faixa ${n}, em ${unitSymbol}`
  const priceLabel = open ? "Preço da faixa aberta" : `Preço da faixa ${n}`

  return (
    <li className="flex flex-col gap-2 border-b border-line px-4 py-3 md:grid md:grid-cols-[200px_220px_220px_44px] md:items-center md:gap-3 md:py-2">
      <span className="text-label text-text-muted md:text-body-sm md:font-normal">
        <span className="md:hidden">
          {open ? "Faixa aberta" : `Faixa ${n}`} ·{" "}
          {legacy ? (
            <>
              {fromAbove === null ? "até" : "acima de"}{" "}
              {bold(fromAbove ?? value.upperLimit)} {unitSymbol} (unidade antiga)
            </>
          ) : fromAbove === null && !open ? (
            "até o limite"
          ) : (
            <>
              acima de {bold(fromAbove)} {unitSymbol}
            </>
          )}
        </span>
        <span className="max-md:hidden">
          {fromAbove === null && !open ? "Até o limite" : <>Acima de {bold(fromAbove)}</>}
        </span>
      </span>

      <div className="grid grid-cols-2 gap-2.5 md:contents">
        <div className="flex flex-col gap-1 md:gap-0">
          <span aria-hidden="true" className="text-caption text-text-muted md:hidden">
            {open || legacy ? "Limite" : `Limite (${unitSymbol})`}
          </span>
          <div className="flex items-center gap-2 text-label text-text-muted">
            <Input
              id={limitId}
              size="compact"
              inputMode="decimal"
              aria-label={limitLabel}
              aria-invalid={errors?.upperLimit ? true : undefined}
              aria-describedby={errors?.upperLimit ? `${limitId}-error` : undefined}
              disabled={readOnly || open}
              value={open ? "sem limite" : value.upperLimit}
              onChange={(event) =>
                onChange?.({ ...value, upperLimit: event.target.value })
              }
              className="max-md:text-number max-md:tabular-nums"
            />
            {!open && <span className="max-md:hidden">{unitSymbol}</span>}
          </div>
        </div>
        <div className="flex flex-col gap-1 md:gap-0">
          <span aria-hidden="true" className="text-caption text-text-muted md:hidden">
            Preço (R$)
          </span>
          <div className="flex items-center gap-2 text-body-sm text-text-muted">
            <span aria-hidden="true" className="max-md:hidden">
              R$
            </span>
            <Input
              id={priceId}
              size="compact"
              inputMode="decimal"
              aria-label={priceLabel}
              aria-invalid={errors?.price ? true : undefined}
              aria-describedby={errors?.price ? `${priceId}-error` : undefined}
              disabled={readOnly}
              value={value.price}
              onChange={(event) => onChange?.({ ...value, price: event.target.value })}
              className="text-number tabular-nums"
            />
          </div>
        </div>
      </div>

      {!readOnly && !open ? (
        <button
          type="button"
          aria-label={`Remover faixa ${n}`}
          onClick={onRemove}
          className="flex min-h-11 items-center text-body-sm font-semibold text-danger-text md:size-11 md:justify-center"
        >
          <XIcon aria-hidden="true" className="size-5 max-md:hidden" />
          <span className="md:hidden">Remover faixa</span>
        </button>
      ) : (
        <span className="max-md:hidden" />
      )}

      {errors?.upperLimit && (
        <div className="md:col-span-4">
          <FieldError id={`${limitId}-error`}>{errors.upperLimit}</FieldError>
        </div>
      )}
      {errors?.price && (
        <div className="md:col-span-4">
          <FieldError id={`${priceId}-error`}>{errors.price}</FieldError>
        </div>
      )}
    </li>
  )
}

export { BandRow }
