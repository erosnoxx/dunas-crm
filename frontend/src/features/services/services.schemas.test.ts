import { describe, expect, it } from "vitest"

import { serviceFormSchema, toPricing, type ServiceFormValues } from "./services.schemas"

const TYPE = "7f1c0a52-0000-4000-8000-000000000002"

const group = (over: Partial<ServiceFormValues["groups"][number]> = {}) => ({
  typeId: TYPE,
  unit: "BTU_PER_HOUR" as const,
  bands: [
    { upperLimit: "12000", price: "300" },
    { upperLimit: "18000", price: "400,5" },
  ],
  openBandPrice: null,
  ...over,
})

const flat = (over: Partial<ServiceFormValues> = {}): ServiceFormValues => ({
  name: "Visita técnica",
  mode: "FLAT",
  price: "150",
  groups: [],
  ...over,
})

const table = (over: Partial<ServiceFormValues> = {}): ServiceFormValues => ({
  name: "Instalação",
  mode: "TABLE",
  price: "",
  groups: [group()],
  ...over,
})

const messages = (values: ServiceFormValues) => {
  const result = serviceFormSchema.safeParse(values)

  return result.success
    ? []
    : result.error.issues.map((issue) => [issue.path.join("."), issue.message])
}

describe("nome", () => {
  it("aceita de 2 a 80 e recusa fora disso", () => {
    expect(messages(flat({ name: "ab" }))).toEqual([])
    expect(messages(flat({ name: "a" }))[0][0]).toBe("name")
    expect(messages(flat({ name: "a".repeat(81) }))[0][0]).toBe("name")
  })
})

describe("preço único", () => {
  it("valor com ponto de milhar é recusado com a mensagem do campo", () => {
    expect(messages(flat({ price: "12.000" }))).toEqual([
      ["price", expect.stringMatching(/só números e vírgula/)],
    ])
  })

  it("3 casas no preço são recusadas", () => {
    expect(messages(flat({ price: "1,234" }))[0][0]).toBe("price")
  })

  it("o preço digitado no outro modo não conta", () => {
    expect(messages(table({ price: "12.000" }))).toEqual([])
  })
})

describe("tabela", () => {
  it("sem tipo na tabela não envia", () => {
    expect(messages(table({ groups: [] }))[0][0]).toBe("groups")
  })

  it("grupo sem faixa não envia", () => {
    expect(messages(table({ groups: [group({ bands: [] })] }))[0][0]).toBe(
      "groups.0.bands",
    )
  })

  it("limite igual ao anterior acusa o campo da faixa", () => {
    const bands = [
      { upperLimit: "12", price: "1" },
      { upperLimit: "12", price: "2" },
    ]

    expect(messages(table({ groups: [group({ bands })] }))).toEqual([
      [
        "groups.0.bands.1.upperLimit",
        "o limite precisa ser maior que o da faixa anterior",
      ],
    ])
  })

  it("limite com milhar e preço vazio acusam cada campo", () => {
    const bands = [{ upperLimit: "12.000", price: "" }]

    expect(messages(table({ groups: [group({ bands })] })).map(([path]) => path)).toEqual(
      ["groups.0.bands.0.upperLimit", "groups.0.bands.0.price"],
    )
  })

  it("faixa aberta marcada exige o preço", () => {
    expect(
      messages(table({ groups: [group({ openBandPrice: "" })] })).map(([path]) => path),
    ).toEqual(["groups.0.openBandPrice"])
  })
})

describe("toPricing", () => {
  it("preço único envia só o preço, com ponto", () => {
    expect(toPricing(flat({ price: "350,5", groups: [group()] }))).toEqual({
      kind: "FLAT",
      price: "350.5",
    })
  })

  it("tabela envia só os grupos, com ponto, e a faixa aberta só se marcada", () => {
    expect(
      toPricing(table({ price: "99", groups: [group({ openBandPrice: "900,25" })] })),
    ).toEqual({
      kind: "TABLE",
      groups: [
        {
          typeId: TYPE,
          unit: "BTU_PER_HOUR",
          bands: [
            { upperLimit: "12000", price: "300" },
            { upperLimit: "18000", price: "400.5" },
          ],
          openBandPrice: "900.25",
        },
      ],
    })
    expect(toPricing(table()).groups?.[0]).not.toHaveProperty("openBandPrice")
  })
})
