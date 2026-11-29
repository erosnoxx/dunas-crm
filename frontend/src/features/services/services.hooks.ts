import {
  keepPreviousData,
  useMutation,
  useQuery,
  useQueryClient,
} from "@tanstack/react-query"

import * as service from "./services.service"

// Chaves: `["services", "list" | "detail", ...]`; salvar invalida a raiz e cobre as duas.
const ROOT = ["services"] as const

/** Trocar de página ou de filtro mantém a lista anterior na tela até a nova chegar. */
export function useServices(input: Parameters<typeof service.listServices>[0]) {
  return useQuery({
    queryKey: [...ROOT, "list", input],
    queryFn: () => service.listServices(input),
    placeholderData: keepPreviousData,
  })
}

export function useService(id: string) {
  return useQuery({
    queryKey: [...ROOT, "detail", id],
    queryFn: () => service.getService(id),
  })
}

function useServiceMutation<TInput, TResult>(
  mutationFn: (input: TInput) => Promise<TResult>,
) {
  const client = useQueryClient()

  return useMutation({
    mutationFn,
    onSuccess: () => client.invalidateQueries({ queryKey: ROOT }),
  })
}

export const useRegisterService = () => useServiceMutation(service.registerService)

export const useUpdateService = () =>
  useServiceMutation(({ id, input }: { id: string; input: service.ServiceInput }) =>
    service.updateService(id, input),
  )

export const useDeactivateService = () => useServiceMutation(service.deactivateService)

export const useReactivateService = () => useServiceMutation(service.reactivateService)
