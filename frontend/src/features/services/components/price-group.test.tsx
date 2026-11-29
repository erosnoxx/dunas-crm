import { render, screen, within } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { describe, expect, it, vi } from "vitest"

import { PriceGroup, type GroupValue } from "./price-group"

const group: GroupValue = {
  typeId: "t1",
  unit: "KILOWATT",
  bands: [
    { upperLimit: "5", price: "400" },
    { upperLimit: "10", price: "600" },
  ],
  openBandPrice: null,
}

const renderGroup = (props: Partial<React.ComponentProps<typeof PriceGroup>> = {}) =>
  render(
    <PriceGroup
      group={group}
      typeName="Inversor"
      characteristicName="Potência"
      unitSymbol="kW"
      {...props}
    />,
  )

describe("PriceGroup", () => {
  it("mostra o cabeçalho com a característica e a unidade e o 'acima de' de cada faixa", () => {
    renderGroup()

    expect(screen.getByRole("heading", { name: "Inversor" })).toBeInTheDocument()
    expect(screen.getByText("Faixas pela potência, em kW")).toBeInTheDocument()
    expect(screen.getAllByRole("listitem")[1]).toHaveTextContent(/acima de\s*5/i)
  })

  it("a característica em sigla (BTUs) não perde as maiúsculas no cabeçalho", () => {
    renderGroup({ characteristicName: "BTUs" })

    expect(screen.getByText("Faixas pela BTUs, em kW")).toBeInTheDocument()
  })

  it("sem faixa aberta avisa que o que passa do último limite fica sem preço automático", () => {
    renderGroup()

    expect(
      screen.getByText(/um inversor acima de 10 kW fica sem preço automático/),
    ).toBeInTheDocument()
  })

  it("marcar a faixa aberta pede o preço, e desmarcar volta a nulo", async () => {
    const onChange = vi.fn()
    renderGroup({ onChange })

    await userEvent.click(screen.getByLabelText("Faixa aberta, acima do último limite"))

    expect(onChange).toHaveBeenCalledWith({ ...group, openBandPrice: "" })
  })

  it("com a faixa aberta mostra o preço dela, sem o aviso", () => {
    renderGroup({ group: { ...group, openBandPrice: "900" } })

    expect(screen.getByLabelText("Preço da faixa aberta")).toHaveValue("900")
    expect(screen.queryByText(/fica sem preço automático/)).toBeNull()
  })

  it("adicionar faixa acrescenta uma faixa vazia ao fim", async () => {
    const onChange = vi.fn()
    renderGroup({ onChange })

    await userEvent.click(screen.getByRole("button", { name: "Adicionar faixa" }))

    expect(onChange).toHaveBeenCalledWith({
      ...group,
      bands: [...group.bands, { upperLimit: "", price: "" }],
    })
  })

  it("remover a faixa do meio reencadeia o 'acima de' da seguinte", async () => {
    const onChange = vi.fn()
    const three = {
      ...group,
      bands: [
        { upperLimit: "5", price: "1" },
        { upperLimit: "10", price: "2" },
        { upperLimit: "15", price: "3" },
      ],
    }
    renderGroup({ group: three, onChange })

    await userEvent.click(screen.getByRole("button", { name: "Remover faixa 2" }))

    expect(onChange).toHaveBeenCalledWith({
      ...three,
      bands: [three.bands[0], three.bands[2]],
    })
  })

  it("somente leitura não tem botões nem campos editáveis", () => {
    renderGroup({ readOnly: true })

    expect(screen.queryByRole("button")).toBeNull()
    for (const field of screen.getAllByRole("textbox")) expect(field).toBeDisabled()
  })

  it("desatualizado mostra o aviso, as faixas antigas na unidade antiga e só lê", async () => {
    const onRedo = vi.fn()
    renderGroup({ stale: true, bandUnitSymbol: "BTU/h", onRedo })

    expect(screen.getByRole("alert")).toHaveTextContent("mudou de BTU/h para kW")
    const limit = screen.getByLabelText("Limite da faixa 1, em BTU/h")

    expect(limit).toBeDisabled()
    expect(screen.queryByRole("button", { name: "Adicionar faixa" })).toBeNull()

    await userEvent.click(screen.getByRole("button", { name: "Refazer faixas em kW" }))

    expect(onRedo).toHaveBeenCalled()
  })

  it("desatualizado e somente leitura (desativado) não oferece refazer", () => {
    renderGroup({
      stale: true,
      readOnly: true,
      bandUnitSymbol: "BTU/h",
      onRedo: () => undefined,
    })

    expect(screen.getByRole("alert")).toBeInTheDocument()
    expect(screen.queryByRole("button", { name: /Refazer faixas/ })).toBeNull()
  })

  it("Remover tipo chama onRemove", async () => {
    const onRemove = vi.fn()
    renderGroup({ onRemove })

    await userEvent.click(
      within(screen.getByRole("region", { name: "Inversor" })).getByRole("button", {
        name: "Remover tipo",
      }),
    )

    expect(onRemove).toHaveBeenCalled()
  })
})
