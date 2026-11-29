import { QueryClientProvider } from "@tanstack/react-query"
import { render, screen, waitFor } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { createRoutesStub } from "react-router"
import { beforeEach, describe, expect, it, vi } from "vitest"

import { createQueryClient } from "@/shared/lib/query-client"

import * as service from "../services.service"
import type { ServiceSummary } from "../services.service"
import { ServicesScreen } from "./services"

vi.mock("../services.service")

const FLAT: ServiceSummary = {
  id: "s1",
  name: "Visita técnica",
  status: "ACTIVE",
  pricingKind: "FLAT",
  price: "120.00",
  bandCount: null,
}
const TABLE: ServiceSummary = {
  id: "s2",
  name: "Instalação",
  status: "ACTIVE",
  pricingKind: "TABLE",
  price: null,
  bandCount: 7,
}

const page = (content: ServiceSummary[]) => ({
  content,
  page: 0,
  size: 100,
  totalElements: content.length,
  totalPages: 1,
})

function renderScreen(canEdit = true) {
  const client = createQueryClient(() => undefined)
  const Stub = createRoutesStub([
    {
      path: "/servicos",
      Component: () => (
        <QueryClientProvider client={client}>
          <ServicesScreen canEdit={canEdit} />
        </QueryClientProvider>
      ),
    },
    { path: "/servicos/novo", Component: () => <p>tela de novo serviço</p> },
  ])

  render(<Stub initialEntries={["/servicos"]} />)

  return userEvent.setup()
}

beforeEach(() => {
  vi.resetAllMocks()
  vi.mocked(service.listServices).mockResolvedValue(page([TABLE, FLAT]))
})

describe("lista", () => {
  it("mostra um serviço de preço único e um de tabela, pedindo só os ativos", async () => {
    renderScreen()

    const flat = (await screen.findByText("Visita técnica")).closest("li") as HTMLElement
    const table = screen.getByText("Instalação").closest("li") as HTMLElement

    expect(flat.textContent?.replace(/\s/g, " ")).toContain("R$ 120,00")
    expect(table).toHaveTextContent(/Tabela.*7 faixas/)
    expect(service.listServices).toHaveBeenCalledWith({
      status: "ACTIVE",
      page: 0,
      size: 100,
    })
  })

  it("repassa a busca e a situação ao serviço", async () => {
    const user = renderScreen()
    await screen.findByText("Visita técnica")

    await user.type(screen.getByLabelText("Buscar serviço"), "vis")
    await user.selectOptions(screen.getByLabelText("Situação"), "ALL")

    await waitFor(() =>
      expect(service.listServices).toHaveBeenLastCalledWith({
        text: "vis",
        status: "ALL",
        page: 0,
        size: 100,
      }),
    )
  })

  it("Administrador e Comercial veem 'Novo serviço', que leva ao cadastro", async () => {
    const user = renderScreen(true)

    await user.click(await screen.findByRole("link", { name: "Novo serviço" }))

    expect(await screen.findByText("tela de novo serviço")).toBeInTheDocument()
  })

  it("o Técnico não vê 'Novo serviço' e lê o aviso de que só consulta", async () => {
    renderScreen(false)
    await screen.findByText("Visita técnica")

    expect(screen.queryByRole("link", { name: "Novo serviço" })).toBeNull()
    expect(
      screen.getByText(/Seu papel \(Técnico\) consulta os serviços/),
    ).toBeInTheDocument()
  })

  it("sem serviços, avisa e oferece cadastrar só a quem edita", async () => {
    vi.mocked(service.listServices).mockResolvedValue(page([]))
    renderScreen(true)

    expect(await screen.findByText("Nenhum serviço encontrado")).toBeInTheDocument()
    expect(screen.getByText(/Cadastre o primeiro/)).toBeInTheDocument()
  })

  it("sem resultado da busca, 'Limpar busca e filtro' volta ao padrão", async () => {
    const user = renderScreen()
    await screen.findByText("Visita técnica")
    vi.mocked(service.listServices).mockImplementation(async (input) =>
      page(input.text ? [] : [FLAT]),
    )

    await user.type(screen.getByLabelText("Buscar serviço"), "zzz")
    expect(await screen.findByText(/Nenhum serviço bate com "zzz"/)).toBeInTheDocument()

    await user.click(screen.getByRole("button", { name: "Limpar busca e filtro" }))

    expect(await screen.findByText("Visita técnica")).toBeInTheDocument()
    expect(screen.getByLabelText("Buscar serviço")).toHaveValue("")
  })

  it("erro da API aparece pelo code, em alerta", async () => {
    vi.mocked(service.listServices).mockRejectedValue({
      code: "forbidden",
      message: "x",
    })
    renderScreen()

    expect(await screen.findByRole("alert")).toHaveTextContent(
      "Você não tem permissão para isto",
    )
  })
})
