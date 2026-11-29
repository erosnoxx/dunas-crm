import { render, screen } from "@testing-library/react"
import { createRoutesStub } from "react-router"
import { describe, expect, it } from "vitest"

import type { ServiceSummary } from "../services.service"
import { ServiceRow } from "./service-row"

const base: ServiceSummary = {
  id: "s1",
  name: "Visita técnica",
  status: "ACTIVE",
  pricingKind: "FLAT",
  price: "350.00",
  bandCount: null,
}

function renderRow(service: ServiceSummary) {
  const Stub = createRoutesStub([
    {
      path: "/",
      Component: () => (
        <ul>
          <ServiceRow service={service} />
        </ul>
      ),
    },
  ])

  render(<Stub />)
}

describe("ServiceRow", () => {
  it("preço único mostra o valor em reais e o link do serviço", async () => {
    renderRow(base)

    const link = await screen.findByRole("link")

    expect(link).toHaveAttribute("href", "/servicos/s1")
    expect(link).toHaveTextContent("Visita técnica")
    expect(link.textContent?.replace(/\s/g, " ")).toContain("R$ 350,00")
    expect(link).toHaveTextContent("Ativo")
  })

  it("tabela mostra o número de faixas", async () => {
    renderRow({ ...base, pricingKind: "TABLE", price: null, bandCount: 7 })

    expect(await screen.findByRole("link")).toHaveTextContent(/Tabela.*· 7 faixas/)
  })

  it("desativado mostra a situação pela forma, não só pela cor", async () => {
    renderRow({ ...base, status: "DEACTIVATED" })

    const link = await screen.findByRole("link")

    expect(link).toHaveTextContent("Desativado")
    expect(link.querySelector("[data-shape='ring']")).not.toBeNull()
  })
})
