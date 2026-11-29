import { QueryClientProvider } from "@tanstack/react-query"
import { act, renderHook, waitFor } from "@testing-library/react"
import type { ReactNode } from "react"
import { beforeEach, describe, expect, it, vi } from "vitest"

import { createQueryClient } from "@/shared/lib/query-client"

import {
  useDeactivateService,
  useReactivateService,
  useRegisterService,
  useService,
  useServices,
  useUpdateService,
} from "./services.hooks"
import * as service from "./services.service"

vi.mock("./services.service")

function setup() {
  const client = createQueryClient(() => undefined)
  const wrapper = ({ children }: { children: ReactNode }) => (
    <QueryClientProvider client={client}>{children}</QueryClientProvider>
  )

  return { client, wrapper }
}

beforeEach(() => vi.resetAllMocks())

const ID = "7f1c0a52-0000-4000-8000-000000000001"
const body = { name: "Visita", pricing: { kind: "FLAT", price: "150" } } as const

describe("leituras", () => {
  it("useServices guarda o resultado sob ['services', 'list', ...]", async () => {
    const page = { content: [], page: 0, size: 20, totalElements: 0, totalPages: 0 }
    vi.mocked(service.listServices).mockResolvedValue(page)
    const input = { page: 0, size: 20 }
    const { client, wrapper } = setup()

    const { result } = renderHook(() => useServices(input), { wrapper })

    await waitFor(() => expect(result.current.data).toEqual(page))
    expect(client.getQueryData(["services", "list", input])).toEqual(page)
  })

  it("useService guarda o detalhe sob ['services', 'detail', id]", async () => {
    vi.mocked(service.getService).mockResolvedValue({ id: ID } as never)
    const { client, wrapper } = setup()

    const { result } = renderHook(() => useService(ID), { wrapper })

    await waitFor(() => expect(result.current.data).toEqual({ id: ID }))
    expect(client.getQueryData(["services", "detail", ID])).toEqual({ id: ID })
  })
})

describe("mutations", () => {
  it("cadastrar chama o serviço e invalida a lista e o detalhe", async () => {
    vi.mocked(service.registerService).mockResolvedValue({ id: ID })
    const { client, wrapper } = setup()
    const invalidate = vi.spyOn(client, "invalidateQueries")
    const { result } = renderHook(() => useRegisterService(), { wrapper })

    await act(() => result.current.mutateAsync(body))

    expect(vi.mocked(service.registerService).mock.calls[0][0]).toEqual(body)
    expect(invalidate).toHaveBeenCalledWith({ queryKey: ["services"] })
  })

  it("salvar passa o id e o corpo e invalida ['services']", async () => {
    vi.mocked(service.updateService).mockResolvedValue()
    const { client, wrapper } = setup()
    const invalidate = vi.spyOn(client, "invalidateQueries")
    const { result } = renderHook(() => useUpdateService(), { wrapper })

    await act(() => result.current.mutateAsync({ id: ID, input: body }))

    expect(service.updateService).toHaveBeenCalledWith(ID, body)
    expect(invalidate).toHaveBeenCalledWith({ queryKey: ["services"] })
  })

  it("desativar e reativar chamam o serviço com o id e invalidam ['services']", async () => {
    vi.mocked(service.deactivateService).mockResolvedValue()
    vi.mocked(service.reactivateService).mockResolvedValue()
    const { client, wrapper } = setup()
    const invalidate = vi.spyOn(client, "invalidateQueries")
    const off = renderHook(() => useDeactivateService(), { wrapper })
    const on = renderHook(() => useReactivateService(), { wrapper })

    await act(() => off.result.current.mutateAsync(ID))
    await act(() => on.result.current.mutateAsync(ID))

    expect(vi.mocked(service.deactivateService).mock.calls[0][0]).toBe(ID)
    expect(vi.mocked(service.reactivateService).mock.calls[0][0]).toBe(ID)
    expect(invalidate).toHaveBeenCalledTimes(2)
  })
})
