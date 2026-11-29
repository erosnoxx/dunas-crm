const BRL = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" })

/** O valor da API em reais, como "R$ 350,00". */
export const formatBRL = (value: string | number) => BRL.format(Number(value))
