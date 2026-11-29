import { useParams } from "react-router"

import { ServiceDetailScreen } from "@/features/services/screens/service-detail"

import { useCanEditServices } from "./servicos.access"
import { useActiveTypes } from "./servicos.types"

/** `/servicos/:id`: o serviço, com a tabela de faixas; quem não edita só lê (ADR-6). */
export default function ServicosId() {
  const { id = "" } = useParams()

  return (
    <ServiceDetailScreen
      serviceId={id}
      canEdit={useCanEditServices()}
      activeTypes={useActiveTypes()}
    />
  )
}
