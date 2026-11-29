import { render, screen } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { describe, expect, it, vi } from "vitest"

import { BandRow } from "./band-row"

const value = { upperLimit: "10", price: "600,00" }

const renderRow = (props: Partial<React.ComponentProps<typeof BandRow>> = {}) =>
  render(
    <ul>
      <BandRow index={1} fromAbove="5" unitSymbol="kW" value={value} {...props} />
    </ul>,
  )

describe("BandRow", () => {
  it("a faixa 2 mostra 'acima de 5' e a primeira não mostra", () => {
    renderRow()
    expect(screen.getByRole("listitem")).toHaveTextContent(/acima de\s*5/i)

    renderRow({ index: 0, fromAbove: null })
    expect(screen.getAllByRole("listitem")[1]).not.toHaveTextContent(/acima de/i)
    expect(screen.getAllByRole("listitem")[1]).toHaveTextContent(/até o limite/i)
  })

  it("faixa antiga (legacy) diz a unidade antiga na legenda do celular", () => {
    renderRow({ legacy: true, fromAbove: "12000", unitSymbol: "BTU/h", readOnly: true })

    expect(screen.getByRole("listitem")).toHaveTextContent(
      /acima de\s*12000\s*BTU\/h \(unidade antiga\)/,
    )
  })

  it("os campos têm rótulo com o número da faixa e a unidade", () => {
    renderRow()

    expect(screen.getByLabelText("Limite da faixa 2, em kW")).toHaveValue("10")
    expect(screen.getByLabelText("Preço da faixa 2")).toHaveValue("600,00")
  })

  it("digitar chama onChange com o campo mudado", async () => {
    const onChange = vi.fn()
    renderRow({ onChange })

    await userEvent.type(screen.getByLabelText("Limite da faixa 2, em kW"), "5")

    expect(onChange).toHaveBeenLastCalledWith({ ...value, upperLimit: "105" })
  })

  it("remover chama onRemove", async () => {
    const onRemove = vi.fn()
    renderRow({ onRemove })

    await userEvent.click(screen.getByRole("button", { name: "Remover faixa 2" }))

    expect(onRemove).toHaveBeenCalled()
  })

  it("somente leitura desabilita os campos e tira o remover", () => {
    renderRow({ readOnly: true })

    expect(screen.getByLabelText("Limite da faixa 2, em kW")).toBeDisabled()
    expect(screen.getByLabelText("Preço da faixa 2")).toBeDisabled()
    expect(screen.queryByRole("button")).toBeNull()
  })

  it("o erro aparece com texto, ligado ao campo por aria-describedby", () => {
    renderRow({ errors: { upperLimit: "o limite precisa ser maior" } })

    const field = screen.getByLabelText("Limite da faixa 2, em kW")
    const error = screen.getByText("o limite precisa ser maior")

    expect(field).toHaveAttribute("aria-invalid", "true")
    expect(field).toHaveAttribute("aria-describedby", error.id)
    expect(error.querySelector("svg")).not.toBeNull()
  })

  it("a faixa aberta tem o limite desabilitado e só o preço editável", () => {
    renderRow({ open: true })

    expect(screen.getByLabelText("Faixa aberta, sem limite")).toBeDisabled()
    expect(screen.getByLabelText("Preço da faixa aberta")).toBeEnabled()
    expect(screen.queryByRole("button")).toBeNull()
  })
})
