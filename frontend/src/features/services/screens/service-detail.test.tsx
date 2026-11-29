import { QueryClientProvider } from "@tanstack/react-query"
import { render, screen, waitFor, within } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { createRoutesStub } from "react-router"
import { beforeEach, describe, expect, it, vi } from "vitest"

import { createQueryClient } from "@/shared/lib/query-client"

import type { TypeInfo } from "../components/groups-editor"
import * as service from "../services.service"
import type { PriceGroup, ServiceDetail } from "../services.service"
import { ServiceDetailScreen } from "./service-detail"

vi.mock("../services.service")
vi.mock("sonner", () => ({ toast: { success: vi.fn() } }))

const AC: TypeInfo = {
  id: "t-ac",
  name: "Ar-condicionado",
  characteristicName: "Capacidade",
  unit: "BTU_PER_HOUR",
}
const INV: TypeInfo = {
  id: "t-inv",
  name: "Inversor",
  characteristicName: "Potência",
  unit: "KILOWATT",
}

const acGroup: PriceGroup = {
  typeId: "t-ac",
  typeName: "Ar-condicionado",
  characteristicName: "Capacidade",
  unit: "BTU_PER_HOUR",
  currentUnit: "BTU_PER_HOUR",
  stale: false,
  bands: [
    { upperLimit: "12000.000", price: "280.00" },
    { upperLimit: "18000.000", price: "350.00" },
  ],
  openBandPrice: "900.00",
}
const invGroup: PriceGroup = {
  typeId: "t-inv",
  typeName: "Inversor",
  characteristicName: "Potência",
  unit: "KILOWATT",
  currentUnit: "KILOWATT",
  stale: false,
  bands: [
    { upperLimit: "5.000", price: "400.00" },
    { upperLimit: "10.000", price: "600.00" },
    { upperLimit: "15.000", price: "850.00" },
  ],
  openBandPrice: null,
}

const table = (
  groups: PriceGroup[],
  over: Partial<ServiceDetail> = {},
): ServiceDetail => ({
  id: "s1",
  name: "Instalação",
  status: "ACTIVE",
  pricingKind: "TABLE",
  price: null,
  groups,
  ...over,
})

function renderScreen(detail: ServiceDetail, canEdit = true, activeTypes = [AC, INV]) {
  vi.mocked(service.getService).mockResolvedValue(detail)
  const client = createQueryClient(() => undefined)
  const Stub = createRoutesStub([
    {
      path: "/servicos/:id",
      Component: () => (
        <QueryClientProvider client={client}>
          <ServiceDetailScreen
            serviceId="s1"
            canEdit={canEdit}
            activeTypes={activeTypes}
          />
        </QueryClientProvider>
      ),
    },
  ])

  render(<Stub initialEntries={["/servicos/s1"]} />)

  return userEvent.setup()
}

const group = (name: string) => screen.getByRole("region", { name })
const save = () => screen.getByRole("button", { name: "Salvar alterações" })
const sent = () => vi.mocked(service.updateService).mock.calls[0]

beforeEach(() => {
  vi.resetAllMocks()
  vi.mocked(service.updateService).mockResolvedValue()
})

describe("tabela", () => {
  it("carrega os grupos e mostra o 'acima de' de cada faixa, com a vírgula e as duas casas", async () => {
    renderScreen(table([acGroup, invGroup]))

    await screen.findByRole("heading", { name: "Instalação" })

    expect(
      within(group("Ar-condicionado")).getAllByRole("listitem")[1],
    ).toHaveTextContent(/acima de\s*12000/i)
    expect(within(group("Inversor")).getAllByRole("listitem")[2]).toHaveTextContent(
      /acima de\s*10/i,
    )
    expect(screen.getAllByLabelText("Preço da faixa 1")[0]).toHaveValue("280,00")
    expect(screen.getByLabelText("Preço da faixa aberta")).toHaveValue("900,00")
  })

  it("editar o limite da faixa 1 atualiza o 'acima de' da 2", async () => {
    const user = renderScreen(table([invGroup]))
    const limit = await screen.findByLabelText("Limite da faixa 1, em kW")

    await user.clear(limit)
    await user.type(limit, "7")

    expect(within(group("Inversor")).getAllByRole("listitem")[1]).toHaveTextContent(
      /acima de\s*7/i,
    )
  })

  it("remover a faixa do meio reencadeia o 'acima de' da seguinte", async () => {
    const user = renderScreen(table([invGroup]))

    await user.click(await screen.findByRole("button", { name: "Remover faixa 2" }))

    expect(within(group("Inversor")).getAllByRole("listitem")[1]).toHaveTextContent(
      /acima de\s*5/i,
    )
    expect(within(group("Inversor")).getAllByRole("listitem")).toHaveLength(2)
  })

  it("limite igual ao anterior mostra o erro no campo e não chama updateService", async () => {
    const user = renderScreen(table([invGroup]))
    const second = await screen.findByLabelText("Limite da faixa 2, em kW")

    await user.clear(second)
    await user.type(second, "5")
    await user.click(save())

    expect(
      await screen.findByText("o limite precisa ser maior que o da faixa anterior"),
    ).toBeInTheDocument()
    expect(second).toHaveAttribute("aria-invalid", "true")
    expect(service.updateService).not.toHaveBeenCalled()
  })

  it("tabela sem grupo e grupo sem faixa não enviam", async () => {
    const user = renderScreen(table([]))

    await user.click(await screen.findByRole("button", { name: "Salvar alterações" }))
    expect(
      await screen.findByText("adicione ao menos um tipo de equipamento"),
    ).toBeInTheDocument()

    await user.click(
      screen.getByRole("button", { name: "Adicionar tipo de equipamento" }),
    )
    await user.selectOptions(screen.getByLabelText("Tipo de equipamento"), "t-inv")
    await user.click(screen.getByRole("button", { name: "Remover faixa 1" }))
    await user.click(save())

    expect(await screen.findByText("adicione ao menos uma faixa")).toBeInTheDocument()
    expect(service.updateService).not.toHaveBeenCalled()
  })

  it("marcar a faixa aberta exige o preço", async () => {
    const user = renderScreen(table([invGroup]))

    await user.click(await screen.findByLabelText("Faixa aberta, acima do último limite"))
    await user.click(save())

    expect(await screen.findByText("informe o valor")).toBeInTheDocument()
    expect(service.updateService).not.toHaveBeenCalled()
  })

  it("salvar envia a tabela inteira, as faixas em ordem e a unidade de cada grupo, com ponto", async () => {
    const user = renderScreen(table([acGroup, invGroup]))

    await user.click(await screen.findByRole("button", { name: "Salvar alterações" }))

    await waitFor(() => expect(service.updateService).toHaveBeenCalled())
    expect(sent()).toEqual([
      "s1",
      {
        name: "Instalação",
        pricing: {
          kind: "TABLE",
          groups: [
            {
              typeId: "t-ac",
              unit: "BTU_PER_HOUR",
              bands: [
                { upperLimit: "12000", price: "280.00" },
                { upperLimit: "18000", price: "350.00" },
              ],
              openBandPrice: "900.00",
            },
            {
              typeId: "t-inv",
              unit: "KILOWATT",
              bands: [
                { upperLimit: "5", price: "400.00" },
                { upperLimit: "10", price: "600.00" },
                { upperLimit: "15", price: "850.00" },
              ],
            },
          ],
        },
      },
    ])
  })

  it("'Adicionar tipo' lista só os tipos ativos fora da tabela e some quando todos estão", async () => {
    const user = renderScreen(table([acGroup]))

    await user.click(
      await screen.findByRole("button", { name: "Adicionar tipo de equipamento" }),
    )

    expect(screen.getAllByRole("option").map((option) => option.textContent)).toEqual([
      "Escolha o tipo",
      "Inversor",
    ])

    await user.selectOptions(screen.getByLabelText("Tipo de equipamento"), "t-inv")

    expect(
      screen.queryByRole("button", { name: "Adicionar tipo de equipamento" }),
    ).toBeNull()
  })
})

describe("tabela desatualizada (ADR-8)", () => {
  const stale: PriceGroup = {
    ...acGroup,
    currentUnit: "KILOWATT",
    stale: true,
    openBandPrice: null,
  }

  it("mostra o aviso e as faixas antigas somente leitura, na unidade antiga", async () => {
    renderScreen(table([stale]))

    expect(await screen.findByRole("alert")).toHaveTextContent("mudou de BTU/h para kW")
    expect(screen.getByLabelText("Limite da faixa 1, em BTU/h")).toBeDisabled()
    expect(screen.getByLabelText("Preço da faixa 1")).toBeDisabled()
  })

  it("salvar sem refazer reenvia o grupo com a unidade antiga, sem reinterpretar", async () => {
    const user = renderScreen(table([stale]))

    await user.click(await screen.findByRole("button", { name: "Salvar alterações" }))

    await waitFor(() => expect(service.updateService).toHaveBeenCalled())
    expect(sent()[1].pricing.groups?.[0]).toEqual({
      typeId: "t-ac",
      unit: "BTU_PER_HOUR",
      bands: [
        { upperLimit: "12000", price: "280.00" },
        { upperLimit: "18000", price: "350.00" },
      ],
    })
  })

  it("'Refazer faixas' limpa o grupo e passa a unidade atual", async () => {
    const user = renderScreen(table([stale]))

    await user.click(await screen.findByRole("button", { name: "Refazer faixas em kW" }))

    expect(screen.queryByRole("alert")).toBeNull()
    expect(within(group("Ar-condicionado")).queryAllByRole("listitem")).toHaveLength(0)

    await user.click(screen.getByRole("button", { name: "Adicionar faixa" }))
    await user.type(screen.getByLabelText("Limite da faixa 1, em kW"), "5")
    await user.type(screen.getByLabelText("Preço da faixa 1"), "100")
    await user.click(save())

    await waitFor(() => expect(service.updateService).toHaveBeenCalled())
    expect(sent()[1].pricing.groups?.[0]).toEqual({
      typeId: "t-ac",
      unit: "KILOWATT",
      bands: [{ upperLimit: "5", price: "100" }],
    })
  })
})

describe("preço único, papéis e situação", () => {
  const flat = table([], { name: "Visita técnica", pricingKind: "FLAT", price: "120.00" })

  it("mostra o preço único com duas casas e salva com ponto", async () => {
    const user = renderScreen(flat)

    expect(await screen.findByLabelText("Preço *")).toHaveValue("120,00")
    await user.click(save())

    await waitFor(() => expect(service.updateService).toHaveBeenCalled())
    expect(sent()).toEqual([
      "s1",
      { name: "Visita técnica", pricing: { kind: "FLAT", price: "120.00" } },
    ])
  })

  it("o Técnico vê tudo somente leitura e sem botões", async () => {
    renderScreen(table([acGroup]), false)

    await screen.findByRole("heading", { name: "Instalação" })

    expect(screen.getByLabelText("Nome do serviço *")).toBeDisabled()
    expect(screen.queryByRole("button", { name: "Salvar alterações" })).toBeNull()
    expect(screen.queryByRole("button", { name: "Desativar serviço" })).toBeNull()
    expect(screen.queryByRole("button", { name: "Adicionar faixa" })).toBeNull()
    expect(screen.getByLabelText("Limite da faixa 1, em BTU/h")).toBeDisabled()
  })

  it("desativado mostra 'Reativar serviço' e tudo somente leitura", async () => {
    vi.mocked(service.reactivateService).mockResolvedValue()
    const user = renderScreen(table([acGroup], { status: "DEACTIVATED" }))

    await user.click(await screen.findByRole("button", { name: "Reativar serviço" }))

    expect(screen.getByLabelText("Nome do serviço *")).toBeDisabled()
    expect(screen.queryByRole("button", { name: "Salvar alterações" })).toBeNull()
    await waitFor(() => expect(service.reactivateService).toHaveBeenCalled())
    expect(vi.mocked(service.reactivateService).mock.calls[0][0]).toBe("s1")
  })

  it("desativar não pede confirmação", async () => {
    vi.mocked(service.deactivateService).mockResolvedValue()
    const user = renderScreen(table([acGroup]))

    await user.click(await screen.findByRole("button", { name: "Desativar serviço" }))

    await waitFor(() => expect(service.deactivateService).toHaveBeenCalled())
    expect(vi.mocked(service.deactivateService).mock.calls[0][0]).toBe("s1")
  })
})

describe("erros pelo code, sem perder o digitado", () => {
  it.each([
    ["service_deactivated", "Este serviço está desativado"],
    ["type_deactivated", "Este tipo está desativado"],
    [
      "concurrent_update",
      "O registro foi alterado ao mesmo tempo por outra operação; tente de novo",
    ],
  ])("%s mostra a mensagem do code em alerta", async (code, text) => {
    vi.mocked(service.updateService).mockRejectedValue({ code, message: "x" })
    const user = renderScreen(table([acGroup]))
    const name = await screen.findByLabelText("Nome do serviço *")

    await user.clear(name)
    await user.type(name, "Instalação nova")
    await user.click(save())

    expect(await screen.findByRole("alert")).toHaveTextContent(text)
    expect(screen.getByLabelText("Nome do serviço *")).toHaveValue("Instalação nova")
    expect(screen.getAllByLabelText("Preço da faixa 1")[0]).toHaveValue("280,00")
  })

  it("nome repetido aparece sob o nome", async () => {
    vi.mocked(service.updateService).mockRejectedValue({
      code: "service_name_taken",
      message: "x",
    })
    const user = renderScreen(table([acGroup]))

    await user.click(await screen.findByRole("button", { name: "Salvar alterações" }))

    expect(
      await screen.findByText("já existe um serviço com esse nome"),
    ).toBeInTheDocument()
  })

  it("serviço inexistente mostra a mensagem do code", async () => {
    vi.mocked(service.getService).mockRejectedValue({
      code: "service_not_found",
      message: "x",
    })
    const client = createQueryClient(() => undefined)
    const Stub = createRoutesStub([
      {
        path: "/servicos/:id",
        Component: () => (
          <QueryClientProvider client={client}>
            <ServiceDetailScreen serviceId="x" canEdit activeTypes={[]} />
          </QueryClientProvider>
        ),
      },
    ])

    render(<Stub initialEntries={["/servicos/x"]} />)

    expect(await screen.findByRole("alert")).toHaveTextContent("Serviço não encontrado")
  })
})
