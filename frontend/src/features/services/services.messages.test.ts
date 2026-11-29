import { describe, expect, it } from "vitest"

import { UNIT_SYMBOL, errorMessage, messageFor } from "./services.messages"

// A tabela de erros de docs/system-design/04-services/usecases.md.
const TABLE: Record<string, string> = {
  forbidden: "você não tem permissão para isto",
  service_not_found: "serviço não encontrado",
  service_name_taken: "já existe um serviço com esse nome",
  service_deactivated: "este serviço está desativado",
  service_not_deactivated: "este serviço não está desativado",
  price_table_empty: "a tabela precisa de ao menos um tipo de equipamento",
  price_table_type_duplicated: "o tipo de equipamento aparece mais de uma vez na tabela",
  price_table_type_without_bands: "cada tipo da tabela precisa de ao menos uma faixa",
  price_band_not_ascending: "o limite de cada faixa precisa ser maior que o da anterior",
  type_not_found: "tipo não encontrado",
  type_deactivated: "este tipo está desativado",
  invalid_price: "o preço precisa ser maior que zero, com até 2 casas decimais",
  invalid_amount: "o valor precisa ser maior que zero, com até 3 casas decimais",
  concurrent_update:
    "o registro foi alterado ao mesmo tempo por outra operação; tente de novo",
}

describe("messageFor", () => {
  it.each(Object.entries(TABLE))("%s tem a mensagem da tabela", (code, message) => {
    expect(messageFor(code, "outra")).toBe(message)
  })

  it("código desconhecido ou ausente cai no texto padrão", () => {
    expect(messageFor("nao_existe", "tente de novo")).toBe("tente de novo")
    expect(messageFor(undefined, "tente de novo")).toBe("tente de novo")
  })
})

describe("errorMessage", () => {
  it("usa o code e começa a frase com maiúscula", () => {
    expect(errorMessage({ code: "service_name_taken", message: "x" })).toBe(
      "Já existe um serviço com esse nome",
    )
  })

  it("sem code conhecido usa o texto da API, e sem nada o texto padrão", () => {
    expect(errorMessage({ code: "zzz", message: "falhou" })).toBe("Falhou")
    expect(errorMessage({})).toBe("Algo deu errado; tente de novo")
  })
})

describe("UNIT_SYMBOL", () => {
  it("traz os símbolos da spec", () => {
    expect(UNIT_SYMBOL).toEqual({
      KILOWATT: "kW",
      WATT: "W",
      WATT_PEAK: "Wp",
      BTU_PER_HOUR: "BTU/h",
    })
  })
})
