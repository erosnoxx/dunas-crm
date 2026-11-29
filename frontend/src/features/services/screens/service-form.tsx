import { zodResolver } from "@hookform/resolvers/zod"
import * as React from "react"
import { useForm } from "react-hook-form"
import { Link, Navigate } from "react-router"

import type { ApiError } from "@/shared/api/api-error"
import { MD_UP, useMediaQuery } from "@/shared/lib/use-media-query"
import { Alert } from "@/shared/ui/alert"
import { Button } from "@/shared/ui/button"

import type { TypeInfo } from "../components/groups-editor"
import { ServiceFields } from "../components/service-fields"
import { LIST_PATH, ServiceFrame } from "../components/service-frame"
import { useRegisterService } from "../services.hooks"
import { errorMessage, messageFor } from "../services.messages"
import { serviceFormSchema, toPricing, type ServiceFormValues } from "../services.schemas"
import type { PricingKind } from "../services.service"

const HELP_TEXT =
  "O preço é por execução do serviço. Escolha Tabela quando o valor muda com o equipamento: você escolhe os tipos e monta as faixas aqui mesmo."

type Props = {
  mode: "create"
  canEdit: boolean
  /** Os tipos ativos do catálogo, para a tabela (calculados na rota, a partir do `catalog`). */
  activeTypes: TypeInfo[]
  /** Depois de salvar: o serviço novo e o modo, para a rota decidir o destino. */
  onSaved: (id: string, kind: PricingKind) => void
}

/**
 * Novo serviço (mockup 5): nome, "Preço único / Tabela" e o preço. O formulário guarda o preço e
 * a tabela ao mesmo tempo, então trocar de modo não perde o que foi digitado, mas só o modo
 * escolhido é validado e enviado. O erro do servidor sai pelo `code`: o nome repetido sob o nome
 * e o preço recusado sob o preço (o texto digitado fica), o resto no aviso. Quem não edita volta
 * para a lista.
 */
function ServiceForm({ canEdit, activeTypes, onSaved }: Props) {
  const isDesktop = useMediaQuery(MD_UP)
  const formId = React.useId()
  const register = useRegisterService()
  const [failure, setFailure] = React.useState<Partial<ApiError> | null>(null)
  const form = useForm<ServiceFormValues>({
    defaultValues: { name: "", mode: "FLAT", price: "", groups: [] },
    resolver: zodResolver(serviceFormSchema),
  })
  const { isSubmitting } = form.formState

  if (!canEdit) return <Navigate to={LIST_PATH} replace />

  const submit = form.handleSubmit(async (values) => {
    setFailure(null)

    try {
      const created = await register.mutateAsync({
        name: values.name,
        pricing: toPricing(values),
      })

      onSaved(created.id, values.mode)
    } catch (e) {
      const error = e as Partial<ApiError>

      if (error.code === "service_name_taken") {
        form.setError("name", { message: messageFor(error.code, "") })
        form.setFocus("name")
      } else if (values.mode === "FLAT" && error.code === "invalid_price") {
        form.setError("price", { message: messageFor(error.code, "") })
        form.setFocus("price")
      } else setFailure(error)
    }
  })

  const save = (
    <Button
      type="submit"
      form={formId}
      size={isDesktop ? "md" : "lg"}
      loading={isSubmitting}
      className={isDesktop ? "md:text-body-sm md:font-semibold" : "min-h-12 w-full"}
    >
      Salvar serviço
    </Button>
  )

  return (
    <ServiceFrame title="Novo serviço" mobileAction={!isDesktop && save}>
      <form
        id={formId}
        noValidate
        onSubmit={submit}
        className="flex flex-col gap-4.5 md:max-w-225 md:gap-5 md:border md:border-line md:bg-panel md:p-6"
      >
        {failure && <Alert tone="danger">{errorMessage(failure)}</Alert>}

        <ServiceFields
          form={form}
          formId={formId}
          types={activeTypes}
          options={activeTypes}
          help={HELP_TEXT}
        />

        {isDesktop && (
          <div className="flex justify-end gap-3">
            <Link
              to={LIST_PATH}
              className="cut-sm inline-flex min-h-11 items-center bg-chip-ok px-5 text-body-sm font-semibold text-text"
            >
              Cancelar
            </Link>
            {save}
          </div>
        )}
      </form>
    </ServiceFrame>
  )
}

export { ServiceForm }
