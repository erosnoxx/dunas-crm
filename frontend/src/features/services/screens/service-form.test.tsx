import { QueryClientProvider } from "@tanstack/react-query"
import { render, screen, waitFor, within } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { createRoutesStub } from "react-router"
import { beforeEach, describe, expect, it, vi } from "vitest"

import { createQueryClient } from "@/shared/lib/query-client"

import type { TypeInfo } from "../components/groups-editor"
import * as service from "../services.service"
import { ServiceForm } from "./service-form"

vi.mock("../services.service")

const AC: TypeInfo = {
  id: "t-ac",
  name: "Ar-condicionado",
  characteristicName: "Capacidade",
  unit: "BTU_PER_HOUR",
}

function renderForm(canEdit = true, onSaved = vi.fn()) {
  const client = createQueryClient(() => undefined)
  const Stub = createRoutesStub([
    {
      path: "/servicos/novo",
      Component: () => (
        <QueryClientProvider client={client}>
          <ServiceForm
            mode="create"
            canEdit={canEdit}
            activeTypes={[AC]}
            onSaved={onSaved}
          />
        </QueryClientProvider>
      ),
    },
    { path: "/servicos", Component: () => <p>tela da lista</p> },
  ])

  render(<Stub initialEntries={["/servicos/novo"]} />)

  return { user: userEvent.setup(), onSaved }
}

const save = () => screen.getByRole("button", { name: "Salvar serviço" })

beforeEach(() => vi.resetAllMocks())

describe("ServiceForm", () => {
  it("quem não edita volta para a lista", async () => {
    renderForm(false)

    expect(await screen.findByText("tela da lista")).toBeInTheDocument()
  })

  it("cadastra preço único com vírgula na tela e ponto no envio", async () => {
    vi.mocked(service.registerService).mockResolvedValue({ id: "novo" })
    const { user, onSaved } = renderForm()

    await user.type(await screen.findByLabelText("Nome do serviço *"), "Visita técnica")
    await user.type(screen.getByLabelText("Preço *"), "120,5")
    await user.click(save())

    await waitFor(() => expect(onSaved).toHaveBeenCalledWith("novo", "FLAT"))
    expect(vi.mocked(service.registerService).mock.calls[0][0]).toEqual({
      name: "Visita técnica",
      pricing: { kind: "FLAT", price: "120.5" },
    })
  })

  it("preço com ponto de milhar mostra a mensagem do campo e não envia", async () => {
    const { user } = renderForm()

    await user.type(await screen.findByLabelText("Nome do serviço *"), "Visita técnica")
    await user.type(screen.getByLabelText("Preço *"), "12.000")
    await user.click(save())

    const price = screen.getByLabelText("Preço *")

    expect(await screen.findByText(/use só números e vírgula/)).toBeInTheDocument()
    expect(price).toHaveAttribute("aria-invalid", "true")
    expect(service.registerService).not.toHaveBeenCalled()
  })

  it("nome repetido (409) aparece no campo e não limpa o formulário", async () => {
    vi.mocked(service.registerService).mockRejectedValue({
      code: "service_name_taken",
      message: "x",
    })
    const { user, onSaved } = renderForm()

    await user.type(await screen.findByLabelText("Nome do serviço *"), "Visita técnica")
    await user.type(screen.getByLabelText("Preço *"), "120")
    await user.click(save())

    expect(
      await screen.findByText("já existe um serviço com esse nome"),
    ).toBeInTheDocument()
    expect(screen.getByLabelText("Nome do serviço *")).toHaveValue("Visita técnica")
    expect(screen.getByLabelText("Preço *")).toHaveValue("120")
    expect(onSaved).not.toHaveBeenCalled()
  })

  it("trocar para Tabela e voltar mantém o preço digitado, e o envio leva só o modo escolhido", async () => {
    vi.mocked(service.registerService).mockResolvedValue({ id: "novo" })
    const { user } = renderForm()

    await user.type(await screen.findByLabelText("Nome do serviço *"), "Instalação")
    await user.type(screen.getByLabelText("Preço *"), "99")
    await user.click(screen.getByRole("button", { name: "Tabela por equipamento" }))
    expect(screen.queryByLabelText("Preço *")).toBeNull()

    await user.click(screen.getByRole("button", { name: "Preço único" }))
    expect(screen.getByLabelText("Preço *")).toHaveValue("99")

    await user.click(save())

    await waitFor(() => expect(service.registerService).toHaveBeenCalled())
    expect(vi.mocked(service.registerService).mock.calls[0][0].pricing).toEqual({
      kind: "FLAT",
      price: "99",
    })
  })

  it("tabela: monta o tipo e as faixas na própria tela e envia tudo, depois navega pelo onSaved", async () => {
    vi.mocked(service.registerService).mockResolvedValue({ id: "novo" })
    const { user, onSaved } = renderForm()

    await user.type(await screen.findByLabelText("Nome do serviço *"), "Instalação")
    await user.click(screen.getByRole("button", { name: "Tabela por equipamento" }))
    await user.click(
      screen.getByRole("button", { name: "Adicionar tipo de equipamento" }),
    )
    await user.selectOptions(screen.getByLabelText("Tipo de equipamento"), "t-ac")

    const group = screen.getByRole("region", { name: "Ar-condicionado" })
    await user.type(within(group).getByLabelText("Limite da faixa 1, em BTU/h"), "12000")
    await user.type(within(group).getByLabelText("Preço da faixa 1"), "280")
    await user.click(save())

    await waitFor(() => expect(onSaved).toHaveBeenCalledWith("novo", "TABLE"))
    expect(vi.mocked(service.registerService).mock.calls[0][0]).toEqual({
      name: "Instalação",
      pricing: {
        kind: "TABLE",
        groups: [
          {
            typeId: "t-ac",
            unit: "BTU_PER_HOUR",
            bands: [{ upperLimit: "12000", price: "280" }],
          },
        ],
      },
    })
  })

  it("tabela sem tipo não envia", async () => {
    const { user } = renderForm()

    await user.type(await screen.findByLabelText("Nome do serviço *"), "Instalação")
    await user.click(screen.getByRole("button", { name: "Tabela por equipamento" }))
    await user.click(save())

    expect(
      await screen.findByText("adicione ao menos um tipo de equipamento"),
    ).toBeInTheDocument()
    expect(service.registerService).not.toHaveBeenCalled()
  })

  it("erro de outro code aparece em alerta pelo code, sem perder o que foi digitado", async () => {
    vi.mocked(service.registerService).mockRejectedValue({
      code: "type_deactivated",
      message: "x",
    })
    const { user } = renderForm()

    await user.type(await screen.findByLabelText("Nome do serviço *"), "Visita técnica")
    await user.type(screen.getByLabelText("Preço *"), "120")
    await user.click(save())

    expect(await screen.findByRole("alert")).toHaveTextContent(
      "Este tipo está desativado",
    )
    expect(screen.getByLabelText("Nome do serviço *")).toHaveValue("Visita técnica")
  })
})
