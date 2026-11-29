import { zodResolver } from "@hookform/resolvers/zod"
import * as React from "react"
import { useForm } from "react-hook-form"
import { toast } from "sonner"

import type { ApiError } from "@/shared/api/api-error"
import { MD_UP, useMediaQuery } from "@/shared/lib/use-media-query"
import { Alert } from "@/shared/ui/alert"
import { Button } from "@/shared/ui/button"
import { Spinner } from "@/shared/ui/spinner"

import { formatDecimal, formatPrice } from "../amount"
import type { TypeInfo } from "../components/groups-editor"
import { ServiceFields } from "../components/service-fields"
import { ServiceFrame } from "../components/service-frame"
import {
  useDeactivateService,
  useReactivateService,
  useService,
  useUpdateService,
} from "../services.hooks"
import { errorMessage, messageFor } from "../services.messages"
import { serviceFormSchema, toPricing, type ServiceFormValues } from "../services.schemas"
import type { ServiceDetail } from "../services.service"

const HELP_TEXT =
  "O preço é por execução do serviço. Na tabela, o valor depende do tipo de equipamento e da característica dele."
const SAVE_HELP =
  "Cada faixa começa onde a anterior termina: não há buraco nem sobreposição. Salvar substitui a tabela inteira."
const DEACTIVATED_TEXT =
  "Este serviço está desativado e não aparece na escolha para orçamentos novos. A tabela fica guardada. Para editar, reative primeiro."
const READ_ONLY_TEXT =
  "Seu papel (Técnico) consulta os serviços. Quem cadastra e altera é o Administrador e o Comercial."

/** Os valores do formulário a partir do serviço salvo: vírgula decimal, preços com duas casas. */
function toValues(detail: ServiceDetail): ServiceFormValues {
  return {
    name: detail.name,
    mode: detail.pricingKind,
    price: detail.price === null ? "" : formatPrice(detail.price),
    groups: detail.groups.map((group) => ({
      typeId: group.typeId,
      // A unidade GUARDADA: salvar sem refazer não reinterpreta as faixas antigas (ADR-8).
      unit: group.unit,
      bands: group.bands.map((band) => ({
        upperLimit: formatDecimal(band.upperLimit),
        price: formatPrice(band.price),
      })),
      openBandPrice:
        group.openBandPrice === null ? null : formatPrice(group.openBandPrice),
    })),
  }
}

/** Os tipos que a tabela pode citar: os dos grupos salvos (com a unidade atual) e os ativos. */
function knownTypes(detail: ServiceDetail, active: TypeInfo[]): TypeInfo[] {
  const saved = detail.groups.map((group) => ({
    id: group.typeId,
    name: group.typeName,
    characteristicName: group.characteristicName,
    unit: group.currentUnit,
  }))

  return [
    ...saved,
    ...active.filter((type) => !saved.some((item) => item.id === type.id)),
  ]
}

type EditorProps = { detail: ServiceDetail; canEdit: boolean; activeTypes: TypeInfo[] }

/**
 * O serviço carregado (mockups 3 e 4). Nome, "Preço único / Tabela" e o preço ou os grupos, em
 * estado local e enviados inteiros ao salvar (ADR-10). Desativado (ou sem poder editar) é só
 * leitura; desativar e reativar não pedem confirmação. O erro do servidor sai pelo `code`, sem
 * perder o que foi digitado: nome repetido sob o nome, preço recusado sob o preço, o resto no aviso.
 */
function Editor({ detail, canEdit, activeTypes }: EditorProps) {
  const isDesktop = useMediaQuery(MD_UP)
  const formId = React.useId()
  const update = useUpdateService()
  const deactivate = useDeactivateService()
  const reactivate = useReactivateService()
  const [failure, setFailure] = React.useState<Partial<ApiError> | null>(null)
  const deactivated = detail.status === "DEACTIVATED"
  const readOnly = !canEdit || deactivated
  const form = useForm<ServiceFormValues>({
    defaultValues: toValues(detail),
    resolver: zodResolver(serviceFormSchema),
  })

  const submit = form.handleSubmit(async (values) => {
    setFailure(null)

    try {
      await update.mutateAsync({
        id: detail.id,
        input: { name: values.name, pricing: toPricing(values) },
      })
      toast.success("Alterações salvas")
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

  const toggle = async (action: typeof deactivate | typeof reactivate) => {
    setFailure(null)

    try {
      await action.mutateAsync(detail.id)
    } catch (e) {
      setFailure(e as Partial<ApiError>)
    }
  }

  const primary = deactivated ? (
    <Button
      type="button"
      size={isDesktop ? "md" : "lg"}
      loading={reactivate.isPending}
      onClick={() => void toggle(reactivate)}
      className={isDesktop ? "md:text-body-sm md:font-semibold" : "min-h-12 w-full"}
    >
      Reativar serviço
    </Button>
  ) : (
    <Button
      type="submit"
      form={formId}
      size={isDesktop ? "md" : "lg"}
      loading={form.formState.isSubmitting}
      className={isDesktop ? "md:text-body-sm md:font-semibold" : "min-h-12 w-full"}
    >
      Salvar alterações
    </Button>
  )
  const secondary = !deactivated && (
    <Button
      type="button"
      variant="danger-text"
      loading={deactivate.isPending}
      onClick={() => void toggle(deactivate)}
      className="min-h-11 justify-center text-body-sm md:justify-start"
    >
      Desativar serviço
    </Button>
  )
  const actions = canEdit && (
    <>
      {primary}
      {secondary}
    </>
  )

  return (
    <ServiceFrame title={detail.name} mobileAction={!isDesktop && actions}>
      <form
        id={formId}
        noValidate
        onSubmit={submit}
        className="flex flex-col gap-4.5 md:max-w-225 md:gap-5 md:border md:border-line md:bg-panel md:p-6"
      >
        {failure && <Alert tone="danger">{errorMessage(failure)}</Alert>}

        {(deactivated || !canEdit) && (
          <p className="bg-chip-ok px-3 py-2.5 text-body-sm">
            {deactivated ? DEACTIVATED_TEXT : READ_ONLY_TEXT}
          </p>
        )}

        <ServiceFields
          form={form}
          formId={formId}
          types={knownTypes(detail, activeTypes)}
          options={activeTypes}
          readOnly={readOnly}
          help={HELP_TEXT}
        />

        {isDesktop && canEdit && (
          <div className="flex items-center gap-6 border-t border-line pt-5">
            {actions}
            {!deactivated && (
              <p className="ml-auto max-w-90 text-caption text-text-muted">{SAVE_HELP}</p>
            )}
          </div>
        )}
        {!isDesktop && canEdit && !deactivated && (
          <p className="text-caption text-text-muted">{SAVE_HELP}</p>
        )}
      </form>
    </ServiceFrame>
  )
}

type Props = { serviceId: string; canEdit: boolean; activeTypes: TypeInfo[] }

/**
 * `/servicos/:id`: carrega o serviço e abre o editor. Depois de salvar, desativar ou reativar a
 * consulta é refeita e o editor recomeça do que está salvo (`key`).
 */
function ServiceDetailScreen({ serviceId, canEdit, activeTypes }: Props) {
  const query = useService(serviceId)
  const failure = query.error as Partial<ApiError> | null

  if (query.data)
    return (
      <Editor
        key={query.dataUpdatedAt}
        detail={query.data}
        canEdit={canEdit}
        activeTypes={activeTypes}
      />
    )

  return (
    <ServiceFrame>
      {failure ? <Alert tone="danger">{errorMessage(failure)}</Alert> : <Spinner />}
    </ServiceFrame>
  )
}

export { ServiceDetailScreen }
