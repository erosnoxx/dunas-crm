import { ChevronLeftIcon } from "lucide-react"
import type { ReactNode } from "react"
import { Link } from "react-router"

import { MD_UP, useMediaQuery } from "@/shared/lib/use-media-query"
import { MobileHeader } from "@/shared/ui/mobile-header"

export const LIST_PATH = "/servicos"

/**
 * A moldura das telas do serviço. Na web: o link "Serviços" e o título no h1 (`display-lg`). No
 * celular: o cabeçalho próprio com "Voltar" (a casca não põe as barras em `/servicos/`) e a ação
 * principal no rodapé fixo, com a folga dela no fim do conteúdo.
 */
function ServiceFrame({
  title,
  mobileAction,
  children,
}: {
  title?: string
  mobileAction?: ReactNode
  children: ReactNode
}) {
  const isDesktop = useMediaQuery(MD_UP)

  if (isDesktop)
    return (
      <main className="flex flex-col gap-5 p-8">
        <div>
          <Link
            to={LIST_PATH}
            className="inline-flex min-h-11 items-center gap-1.5 text-body-sm font-semibold text-text-muted"
          >
            <ChevronLeftIcon aria-hidden="true" strokeWidth={2.5} className="size-4.5" />
            Serviços
          </Link>
          {title && <h1 className="text-display-lg">{title}</h1>}
        </div>
        {children}
      </main>
    )

  return (
    <>
      <MobileHeader to={LIST_PATH} title={title} />
      <main
        className={
          mobileAction
            ? "flex flex-col gap-4.5 px-4 pt-5 pb-32"
            : "flex flex-col gap-4.5 p-4 pt-5"
        }
      >
        {children}
      </main>
      {mobileAction && (
        <div className="fixed inset-x-0 bottom-0 flex flex-col gap-1 border-t border-line bg-nav px-4 py-3">
          {mobileAction}
        </div>
      )}
    </>
  )
}

export { ServiceFrame }
