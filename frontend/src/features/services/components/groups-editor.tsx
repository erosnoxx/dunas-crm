import { PlusIcon } from "lucide-react"
import * as React from "react"

import { NativeSelect } from "@/shared/ui/native-select"

import { UNIT_SYMBOL } from "../services.messages"
import type { Unit } from "../services.service"
import { PriceGroup, type GroupErrors, type GroupValue } from "./price-group"

/** Um tipo de equipamento como a tela o conhece: o nome, a característica e a unidade ATUAL dela. */
export type TypeInfo = {
  id: string
  name: string
  characteristicName: string
  unit: Unit
}

type Props = {
  groups: GroupValue[]
  /** Todo tipo que a tabela pode citar (ativo ou não), para o nome e a unidade atual dos grupos. */
  types: TypeInfo[]
  /** Os tipos que ainda podem entrar: os ativos. Os que já estão na tabela não são oferecidos. */
  options: TypeInfo[]
  errors?: (GroupErrors | undefined)[]
  readOnly?: boolean
  onChange: (groups: GroupValue[]) => void
}

/**
 * Os grupos da tabela de preço e o "Adicionar tipo de equipamento" (mockups 3 e 4). O tipo novo
 * nasce com uma faixa em branco, na unidade atual dele; "Refazer faixas" (grupo desatualizado)
 * limpa as faixas e passa a unidade atual. O link some quando todos os tipos ativos já estão.
 */
function GroupsEditor({
  groups,
  types,
  options,
  errors,
  readOnly = false,
  onChange,
}: Props) {
  const [picking, setPicking] = React.useState(false)
  const id = React.useId()
  const addable = options.filter(
    (type) => !groups.some((group) => group.typeId === type.id),
  )
  const replace = (index: number, group: GroupValue) =>
    onChange(groups.map((item, i) => (i === index ? group : item)))

  return (
    <div className="flex flex-col gap-5">
      {groups.map((group, index) => {
        const type = types.find((item) => item.id === group.typeId)
        const current = type?.unit
        // Desatualizado é a unidade guardada diferente da atual (ADR-8), até a pessoa refazer.
        const stale = current !== undefined && current !== group.unit

        return (
          <PriceGroup
            key={group.typeId}
            group={group}
            typeName={type?.name ?? "Tipo de equipamento"}
            characteristicName={type?.characteristicName ?? "característica"}
            unitSymbol={UNIT_SYMBOL[(current ?? group.unit) as Unit]}
            bandUnitSymbol={UNIT_SYMBOL[group.unit as Unit]}
            stale={stale}
            readOnly={readOnly}
            errors={errors?.[index]}
            onChange={(next) => replace(index, next)}
            onRemove={() => onChange(groups.filter((_, i) => i !== index))}
            onRedo={() =>
              current && replace(index, { ...group, unit: current, bands: [] })
            }
          />
        )
      })}

      {!readOnly && addable.length > 0 && (
        <div className="flex flex-col gap-1.5 self-start">
          {picking ? (
            <>
              <label htmlFor={`${id}-type`} className="text-label">
                Tipo de equipamento
              </label>
              <NativeSelect
                id={`${id}-type`}
                size="compact"
                defaultValue=""
                autoFocus
                onChange={(event) => {
                  const type = addable.find((item) => item.id === event.target.value)

                  if (!type) return
                  setPicking(false)
                  onChange([
                    ...groups,
                    {
                      typeId: type.id,
                      unit: type.unit,
                      bands: [{ upperLimit: "", price: "" }],
                      openBandPrice: null,
                    },
                  ])
                }}
              >
                <option value="" disabled>
                  Escolha o tipo
                </option>
                {addable.map((type) => (
                  <option key={type.id} value={type.id}>
                    {type.name}
                  </option>
                ))}
              </NativeSelect>
            </>
          ) : (
            <button
              type="button"
              onClick={() => setPicking(true)}
              className="inline-flex min-h-11 items-center gap-1.5 text-body-sm font-semibold text-brand-text"
            >
              <PlusIcon aria-hidden="true" strokeWidth={2.5} className="size-4" />
              Adicionar tipo de equipamento
            </button>
          )}
        </div>
      )}
    </div>
  )
}

export { GroupsEditor }
