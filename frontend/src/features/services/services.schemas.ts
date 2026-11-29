import { z } from "zod"

import { parseDecimal } from "./amount"
import { validateBands } from "./pricing"
import type { PricingInput, Unit } from "./services.service"

const PRICE_DECIMALS = 2
const LIMIT_DECIMALS = 3
const UNITS = ["KILOWATT", "WATT", "WATT_PEAK", "BTU_PER_HOUR"] as const

// Limites de docs/system-design/04-services/domain-model.md. Aparar as pontas é seguro: nome não é senha.
const name = z
  .string()
  .trim()
  .min(2, "o nome tem no mínimo 2 caracteres")
  .max(80, "o nome tem no máximo 80 caracteres")

const band = z.object({ upperLimit: z.string(), price: z.string() })

const group = z.object({
  typeId: z.string().min(1),
  unit: z.enum(UNITS),
  bands: z.array(band),
  /** Nulo: sem faixa aberta. Texto (mesmo vazio): faixa aberta marcada, o preço é obrigatório. */
  openBandPrice: z.string().nullable(),
})

/**
 * O formulário guarda o preço único e a tabela ao mesmo tempo, para trocar de modo sem perder
 * o que foi digitado; só o modo escolhido é validado e enviado (`toPricing`).
 */
export const serviceFormSchema = z
  .object({
    name,
    mode: z.enum(["FLAT", "TABLE"]),
    price: z.string(),
    groups: z.array(group),
  })
  .superRefine((values, context) => {
    const check = (value: string, decimals: number, path: (string | number)[]) => {
      const parsed = parseDecimal(value, decimals)

      if (!parsed.ok) context.addIssue({ code: "custom", message: parsed.reason, path })
    }

    if (values.mode === "FLAT") return check(values.price, PRICE_DECIMALS, ["price"])

    if (values.groups.length === 0)
      return context.addIssue({
        code: "custom",
        message: "adicione ao menos um tipo de equipamento",
        path: ["groups"],
      })

    values.groups.forEach((item, g) => {
      if (item.bands.length === 0)
        return context.addIssue({
          code: "custom",
          message: "adicione ao menos uma faixa",
          path: ["groups", g, "bands"],
        })

      const notAscending = validateBands(item.bands)

      item.bands.forEach((row, b) => {
        const at = ["groups", g, "bands", b]

        if (notAscending.includes(b))
          context.addIssue({
            code: "custom",
            message: "o limite precisa ser maior que o da faixa anterior",
            path: [...at, "upperLimit"],
          })
        else check(row.upperLimit, LIMIT_DECIMALS, [...at, "upperLimit"])

        check(row.price, PRICE_DECIMALS, [...at, "price"])
      })

      if (item.openBandPrice !== null)
        check(item.openBandPrice, PRICE_DECIMALS, ["groups", g, "openBandPrice"])
    })
  })

export type ServiceFormValues = z.infer<typeof serviceFormSchema>

/** O corpo do preço só do modo escolhido, com ponto decimal; chame depois de validar. */
export function toPricing(values: ServiceFormValues): PricingInput {
  const dot = (text: string) => text.replace(",", ".")

  if (values.mode === "FLAT") return { kind: "FLAT", price: dot(values.price) }

  return {
    kind: "TABLE",
    groups: values.groups.map((item) => ({
      typeId: item.typeId,
      unit: item.unit as Unit,
      bands: item.bands.map((row) => ({
        upperLimit: dot(row.upperLimit),
        price: dot(row.price),
      })),
      ...(item.openBandPrice === null ? {} : { openBandPrice: dot(item.openBandPrice) }),
    })),
  }
}
