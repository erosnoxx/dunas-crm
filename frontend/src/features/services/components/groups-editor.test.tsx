import { render, screen } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { describe, expect, it, vi } from "vitest"

import { GroupsEditor, type TypeInfo } from "./groups-editor"
import type { GroupValue } from "./price-group"

const AC: TypeInfo = {
  id: "ac",
  name: "Ar-condicionado",
  characteristicName: "Capacidade",
  unit: "KILOWATT",
}
const INV: TypeInfo = {
  id: "inv",
  name: "Inversor",
  characteristicName: "Potência",
  unit: "KILOWATT",
}

const group = (typeId: string, unit: GroupValue["unit"] = "KILOWATT"): GroupValue => ({
  typeId,
  unit,
  bands: [{ upperLimit: "5", price: "100" }],
  openBandPrice: null,
})

describe("GroupsEditor", () => {
  it("oferece só os tipos ativos que ainda não estão na tabela", async () => {
    render(
      <GroupsEditor
        groups={[group("ac")]}
        types={[AC, INV]}
        options={[AC, INV]}
        onChange={() => undefined}
      />,
    )

    await userEvent.click(
      screen.getByRole("button", { name: "Adicionar tipo de equipamento" }),
    )

    const options = screen.getAllByRole("option").map((option) => option.textContent)

    expect(options).toEqual(["Escolha o tipo", "Inversor"])
  })

  it("o link some quando todos os tipos ativos já estão na tabela", () => {
    render(
      <GroupsEditor
        groups={[group("ac"), group("inv")]}
        types={[AC, INV]}
        options={[AC, INV]}
        onChange={() => undefined}
      />,
    )

    expect(
      screen.queryByRole("button", { name: "Adicionar tipo de equipamento" }),
    ).toBeNull()
  })

  it("escolher o tipo acrescenta o grupo, na unidade atual, com uma faixa em branco", async () => {
    const onChange = vi.fn()
    render(<GroupsEditor groups={[]} types={[INV]} options={[INV]} onChange={onChange} />)

    await userEvent.click(
      screen.getByRole("button", { name: "Adicionar tipo de equipamento" }),
    )
    await userEvent.selectOptions(screen.getByLabelText("Tipo de equipamento"), "inv")

    expect(onChange).toHaveBeenCalledWith([
      {
        typeId: "inv",
        unit: "KILOWATT",
        bands: [{ upperLimit: "", price: "" }],
        openBandPrice: null,
      },
    ])
  })

  it("grupo na unidade antiga é desatualizado: aviso, faixas antigas e 'Refazer faixas' troca a unidade", async () => {
    const onChange = vi.fn()
    const old = group("ac", "BTU_PER_HOUR")
    render(<GroupsEditor groups={[old]} types={[AC]} options={[]} onChange={onChange} />)

    expect(screen.getByRole("alert")).toHaveTextContent("mudou de BTU/h para kW")
    expect(screen.getByLabelText("Limite da faixa 1, em BTU/h")).toBeDisabled()

    await userEvent.click(screen.getByRole("button", { name: "Refazer faixas em kW" }))

    expect(onChange).toHaveBeenCalledWith([{ ...old, unit: "KILOWATT", bands: [] }])
  })

  it("tipo que saiu do catálogo ativo continua na tabela, com o nome dele", () => {
    render(
      <GroupsEditor
        groups={[group("inv")]}
        types={[INV]}
        options={[]}
        onChange={() => undefined}
      />,
    )

    expect(screen.getByRole("heading", { name: "Inversor" })).toBeInTheDocument()
  })

  it("somente leitura não oferece adicionar tipo", () => {
    render(
      <GroupsEditor
        groups={[]}
        types={[INV]}
        options={[INV]}
        readOnly
        onChange={() => undefined}
      />,
    )

    expect(screen.queryByRole("button")).toBeNull()
  })
})
