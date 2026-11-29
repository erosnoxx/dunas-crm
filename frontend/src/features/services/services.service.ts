import { ensureCsrfCookie } from "@/shared/api/csrf"
import { httpClient } from "@/shared/api/http-client"
import type { Page } from "@/shared/api/page"

export type ServiceStatus = "ACTIVE" | "DEACTIVATED"
export type StatusFilter = ServiceStatus | "ALL"
export type PricingKind = "FLAT" | "TABLE"
export type Unit = "KILOWATT" | "WATT" | "WATT_PEAK" | "BTU_PER_HOUR"

/** Valor que a API manda como texto ou número JSON; a tela o formata (`formatDecimal`). */
type Decimal = string | number

export type ServiceSummary = {
  id: string
  name: string
  status: ServiceStatus
  pricingKind: PricingKind
  /** Só no preço único. */
  price: Decimal | null
  /** Só na tabela: as faixas fechadas de todos os grupos. */
  bandCount: number | null
}

export type PriceGroup = {
  typeId: string
  typeName: string
  characteristicName: string
  /** A unidade em que os limites foram digitados. */
  unit: Unit
  /** A unidade atual da característica do tipo. */
  currentUnit: Unit
  /** `unit` diferente de `currentUnit`: a tabela está desatualizada (ADR-8). */
  stale: boolean
  bands: { upperLimit: Decimal; price: Decimal }[]
  openBandPrice: Decimal | null
}

export type ServiceDetail = {
  id: string
  name: string
  status: ServiceStatus
  pricingKind: PricingKind
  price: Decimal | null
  groups: PriceGroup[]
}

/** O corpo do preço dos `POST` e `PUT`: números com ponto, faixas em ordem crescente do limite. */
export type PricingInput = {
  kind: PricingKind
  price?: string
  groups?: {
    typeId: string
    unit: Unit
    bands: { upperLimit: string; price: string }[]
    openBandPrice?: string
  }[]
}

export type ServiceInput = { name: string; pricing: PricingInput }

const SERVICES = "/services"

export async function listServices(input: {
  text?: string
  status?: StatusFilter
  page: number
  size: number
}): Promise<Page<ServiceSummary>> {
  const { data } = await httpClient.get<Page<ServiceSummary>>(SERVICES, { params: input })

  return data
}

export async function getService(id: string): Promise<ServiceDetail> {
  const { data } = await httpClient.get<ServiceDetail>(`${SERVICES}/${id}`)

  return data
}

export async function registerService(input: ServiceInput): Promise<{ id: string }> {
  await ensureCsrfCookie()
  const { data } = await httpClient.post<{ id: string }>(SERVICES, input)

  return data
}

export async function updateService(id: string, input: ServiceInput): Promise<void> {
  await ensureCsrfCookie()
  await httpClient.put(`${SERVICES}/${id}`, input)
}

export async function deactivateService(id: string): Promise<void> {
  await ensureCsrfCookie()
  await httpClient.post(`${SERVICES}/${id}/deactivation`)
}

export async function reactivateService(id: string): Promise<void> {
  await ensureCsrfCookie()
  await httpClient.post(`${SERVICES}/${id}/reactivation`)
}
