import { ServicesScreen } from "@/features/services/screens/services"

import { useCanEditServices } from "./servicos.access"

/** `/servicos`: a lista, de todos os papéis; só Administrador e Comercial editam (ADR-6). */
export default function Servicos() {
  return <ServicesScreen canEdit={useCanEditServices()} />
}
