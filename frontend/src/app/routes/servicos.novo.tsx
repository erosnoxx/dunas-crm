import { useNavigate } from "react-router"

import { ServiceForm } from "@/features/services/screens/service-form"

import { useCanEditServices } from "./servicos.access"
import { useActiveTypes } from "./servicos.types"

/** `/servicos/novo`: o cadastro; quem não edita volta para a lista. A tabela salva abre o serviço. */
export default function ServicosNovo() {
  const navigate = useNavigate()

  return (
    <ServiceForm
      mode="create"
      canEdit={useCanEditServices()}
      activeTypes={useActiveTypes()}
      onSaved={(id, kind) =>
        void navigate(kind === "TABLE" ? `/servicos/${id}` : "/servicos")
      }
    />
  )
}
