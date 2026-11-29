import { UNKNOWN_ERROR_MESSAGE, type ApiError } from "@/shared/api/api-error"

import type { ServiceStatus, Unit } from "./services.service"

/**
 * Mensagens da tabela de erros de docs/system-design/04-services/usecases.md, por `code`;
 * `type_not_found`, `type_deactivated` e `invalid_amount` repetem as do catálogo.
 */
const MESSAGES: Record<string, string> = {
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

export function messageFor(code: string | undefined, fallback: string): string {
  return (code !== undefined && MESSAGES[code]) || fallback
}

/** A mensagem de um erro da API para o aviso: pelo `code`, senão a da própria API; a frase começa com maiúscula. */
export function errorMessage(error: Partial<ApiError>): string {
  const text = messageFor(error.code, error.message || UNKNOWN_ERROR_MESSAGE)

  return text.charAt(0).toUpperCase() + text.slice(1)
}

export const UNIT_SYMBOL: Record<Unit, string> = {
  KILOWATT: "kW",
  WATT: "W",
  WATT_PEAK: "Wp",
  BTU_PER_HOUR: "BTU/h",
}

export const STATUS_LABEL: Record<ServiceStatus, string> = {
  ACTIVE: "Ativo",
  DEACTIVATED: "Desativado",
}
