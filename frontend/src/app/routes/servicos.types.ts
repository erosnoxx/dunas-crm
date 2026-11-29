import { useEquipmentTypes } from "@/features/catalog/catalog.hooks"
import type { TypeInfo } from "@/features/services/components/groups-editor"

// shortcut: lê só os 100 primeiros tipos ativos; paginar a escolha se o catálogo passar disso.
const ACTIVE_TYPES = { status: "ACTIVE", page: 0, size: 100 } as const

/**
 * Os tipos ativos do catálogo no formato da tela de serviços: nome, característica e unidade
 * atual. `app/` compõe as features (uma não importa a outra); tipo sem característica não entra.
 */
export function useActiveTypes(): TypeInfo[] {
  const { data } = useEquipmentTypes(ACTIVE_TYPES)

  return (data?.content ?? []).flatMap((type) => {
    const characteristic = type.characteristics[0]

    return characteristic
      ? [
          {
            id: type.id,
            name: type.name,
            characteristicName: characteristic.name,
            unit: characteristic.unit,
          },
        ]
      : []
  })
}
