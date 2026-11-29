import { render, screen } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { describe, expect, it, vi } from "vitest"

import { PricingModeToggle } from "./pricing-mode-toggle"

describe("PricingModeToggle", () => {
  it("marca só o modo escolhido com aria-pressed", () => {
    render(<PricingModeToggle value="TABLE" onChange={() => undefined} />)

    const [flat, table] = screen.getAllByRole("button")

    expect(flat).toHaveAttribute("aria-pressed", "false")
    expect(table).toHaveAttribute("aria-pressed", "true")
  })

  it("clicar no outro modo chama onChange com ele", async () => {
    const onChange = vi.fn()
    render(<PricingModeToggle value="FLAT" onChange={onChange} />)

    await userEvent.click(screen.getAllByRole("button")[1])

    expect(onChange).toHaveBeenCalledWith("TABLE")
  })

  it("desabilitado não deixa trocar, e os botões têm 44 px", async () => {
    const onChange = vi.fn()
    render(<PricingModeToggle value="FLAT" onChange={onChange} disabled />)

    const buttons = screen.getAllByRole("button")
    await userEvent.click(buttons[1])

    expect(onChange).not.toHaveBeenCalled()
    for (const button of buttons) expect(button).toHaveClass("h-11")
  })
})
