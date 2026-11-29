import { useController, type UseFormReturn } from "react-hook-form"

import { FieldError } from "@/shared/ui/field-error"
import { Input } from "@/shared/ui/input"
import { Label } from "@/shared/ui/label"

import type { ServiceFormValues } from "../services.schemas"
import { groupErrors } from "./group-errors"
import { GroupsEditor, type TypeInfo } from "./groups-editor"
import { PricingModeToggle } from "./pricing-mode-toggle"

const NAME_MAX = 80

type Props = {
  form: UseFormReturn<ServiceFormValues>
  formId: string
  /** Todo tipo que a tabela pode citar, para o nome e a unidade atual dos grupos. */
  types: TypeInfo[]
  /** Os tipos ativos, os únicos que podem entrar na tabela. */
  options: TypeInfo[]
  readOnly?: boolean
  help: string
}

/** As ligações de acessibilidade de um campo com erro (o texto do erro descreve o campo). */
const invalid = (id: string, error: string | undefined) => ({
  "aria-invalid": error ? true : undefined,
  "aria-describedby": error ? `${id}-error` : undefined,
})

/**
 * Os campos do serviço (mockups 3 a 5): nome, "Preço único / Tabela" e o preço ou os grupos da
 * tabela. O formulário guarda o preço e a tabela ao mesmo tempo, então trocar de modo não perde
 * o que foi digitado; só o modo escolhido é validado e enviado (`toPricing`).
 */
function ServiceFields({ form, formId, types, options, readOnly = false, help }: Props) {
  const mode = useController({ control: form.control, name: "mode" })
  const groups = useController({ control: form.control, name: "groups" })
  const { errors } = form.formState
  const nameError = errors.name?.message
  const priceError = errors.price?.message
  const rootError =
    typeof errors.groups?.message === "string" ? errors.groups.message : undefined

  return (
    <>
      <div className="flex flex-col gap-1.5 md:w-110">
        <Label htmlFor={`${formId}-name`}>Nome do serviço *</Label>
        <Input
          id={`${formId}-name`}
          size="compact"
          type="text"
          autoComplete="off"
          maxLength={NAME_MAX}
          disabled={readOnly}
          {...invalid(`${formId}-name`, nameError)}
          {...form.register("name")}
        />
        {nameError && <FieldError id={`${formId}-name-error`}>{nameError}</FieldError>}
      </div>

      <div className="flex flex-col gap-1.5">
        <span className="text-label">Como o preço é definido</span>
        <PricingModeToggle
          value={mode.field.value}
          onChange={mode.field.onChange}
          disabled={readOnly}
        />
        <p className="text-caption text-text-muted">{help}</p>
      </div>

      {mode.field.value === "FLAT" ? (
        <div className="flex flex-col gap-1.5 md:w-110">
          <Label htmlFor={`${formId}-price`}>Preço *</Label>
          <div className="flex items-center gap-2.5 text-body text-text-muted">
            R$
            <Input
              id={`${formId}-price`}
              size="compact"
              inputMode="decimal"
              autoComplete="off"
              disabled={readOnly}
              className="text-number tabular-nums"
              {...invalid(`${formId}-price`, priceError)}
              {...form.register("price")}
            />
          </div>
          {priceError && (
            <FieldError id={`${formId}-price-error`}>{priceError}</FieldError>
          )}
        </div>
      ) : (
        <>
          <GroupsEditor
            groups={groups.field.value}
            types={types}
            options={options}
            readOnly={readOnly}
            errors={groupErrors(errors.groups)}
            onChange={groups.field.onChange}
          />
          {rootError && (
            <FieldError id={`${formId}-groups-error`}>{rootError}</FieldError>
          )}
        </>
      )}
    </>
  )
}

export { ServiceFields }
