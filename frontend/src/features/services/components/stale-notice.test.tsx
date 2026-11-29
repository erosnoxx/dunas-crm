import { render, screen } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { describe, expect, it, vi } from "vitest"

import { StaleNotice } from "./stale-notice"

describe("StaleNotice", () => {
  it("avisa com texto e ícone, citando as duas unidades", () => {
    render(<StaleNotice oldUnit="BTU/h" newUnit="kW" onRedo={() => undefined} />)

    const alert = screen.getByRole("alert")

    expect(alert).toHaveTextContent("Tabela desatualizada.")
    expect(alert).toHaveTextContent("mudou de BTU/h para kW")
    expect(alert.querySelector("svg")).not.toBeNull()
  })

  it("'Refazer faixas em kW' chama onRedo e as faixas antigas ficam no meio", async () => {
    const onRedo = vi.fn()
    render(
      <StaleNotice oldUnit="BTU/h" newUnit="kW" onRedo={onRedo}>
        <p>faixas antigas</p>
      </StaleNotice>,
    )

    await userEvent.click(screen.getByRole("button", { name: "Refazer faixas em kW" }))

    expect(onRedo).toHaveBeenCalled()
    expect(screen.getByText("faixas antigas")).toBeInTheDocument()
  })
})
