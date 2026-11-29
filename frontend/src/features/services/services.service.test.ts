import { beforeEach, describe, expect, it, vi } from "vitest"

import { ensureCsrfCookie } from "@/shared/api/csrf"
import { httpClient } from "@/shared/api/http-client"

import * as service from "./services.service"

vi.mock("@/shared/api/http-client", () => ({
  httpClient: { get: vi.fn(), post: vi.fn(), put: vi.fn(), delete: vi.fn() },
}))
vi.mock("@/shared/api/csrf", () => ({ ensureCsrfCookie: vi.fn() }))

const http = vi.mocked(httpClient)
const csrf = vi.mocked(ensureCsrfCookie)
const ID = "7f1c0a52-0000-4000-8000-000000000001"
const TYPE = "7f1c0a52-0000-4000-8000-000000000002"

beforeEach(() => {
  vi.resetAllMocks()
  for (const verb of ["get", "post", "put", "delete"] as const)
    http[verb].mockResolvedValue({ data: undefined })
})

describe("leituras", () => {
  it("listServices: GET /services com os filtros como params, sem CSRF", async () => {
    const page = { content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 }
    http.get.mockResolvedValue({ data: page })
    const input = { text: "vis", status: "ALL", page: 0, size: 20 } as const

    expect(await service.listServices(input)).toBe(page)
    expect(http.get).toHaveBeenCalledWith("/services", { params: input })
    expect(csrf).not.toHaveBeenCalled()
  })

  it("getService: GET /services/{id} e devolve o corpo", async () => {
    http.get.mockResolvedValue({ data: { id: ID } })

    expect(await service.getService(ID)).toEqual({ id: ID })
    expect(http.get).toHaveBeenCalledWith(`/services/${ID}`)
  })
})

describe("escritas", () => {
  const flat: service.PricingInput = { kind: "FLAT", price: "150.5" }
  const table: service.PricingInput = {
    kind: "TABLE",
    groups: [
      {
        typeId: TYPE,
        unit: "BTU_PER_HOUR",
        bands: [
          { upperLimit: "12000", price: "300" },
          { upperLimit: "18000.5", price: "400" },
        ],
        openBandPrice: "900",
      },
    ],
  }

  it("registerService: CSRF, POST com o preço no corpo (ponto decimal) e devolve o id", async () => {
    http.post.mockResolvedValue({ data: { id: ID } })

    expect(await service.registerService({ name: "Visita", pricing: flat })).toEqual({
      id: ID,
    })
    expect(csrf).toHaveBeenCalledOnce()
    expect(http.post).toHaveBeenCalledWith("/services", { name: "Visita", pricing: flat })
  })

  it("registerService leva a tabela inteira, faixas em ordem", async () => {
    await service.registerService({ name: "Instalação", pricing: table })

    expect(http.post).toHaveBeenCalledWith("/services", {
      name: "Instalação",
      pricing: table,
    })
  })

  it("updateService: CSRF e PUT /services/{id}", async () => {
    await service.updateService(ID, { name: "Visita", pricing: flat })

    expect(csrf).toHaveBeenCalledOnce()
    expect(http.put).toHaveBeenCalledWith(`/services/${ID}`, {
      name: "Visita",
      pricing: flat,
    })
  })

  it("deactivateService e reactivateService: CSRF e POST sem corpo", async () => {
    await service.deactivateService(ID)
    await service.reactivateService(ID)

    expect(csrf).toHaveBeenCalledTimes(2)
    expect(http.post).toHaveBeenNthCalledWith(1, `/services/${ID}/deactivation`)
    expect(http.post).toHaveBeenNthCalledWith(2, `/services/${ID}/reactivation`)
  })
})
