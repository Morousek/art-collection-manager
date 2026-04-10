import { useState } from 'react'
import { NavLink, useNavigate, useLocation } from 'react-router'
import { useTranslation } from 'react-i18next'
import { ChevronRight, ChevronDown, ArrowLeft, Layers } from 'lucide-react'
import { useCollections } from '../../hooks/collections/useCollections'
import type { CollectionResponse, CollectionTreeNode } from '../../types/collections'

function buildTree(items: CollectionResponse[]): CollectionTreeNode[] {
  const map = new Map<string, CollectionTreeNode>()
  items.forEach((c) => map.set(c.id, { ...c, children: [] }))
  const roots: CollectionTreeNode[] = []
  items.forEach((c) => {
    const node = map.get(c.id)!
    if (c.parentId && map.has(c.parentId)) {
      map.get(c.parentId)!.children.push(node)
    } else {
      roots.push(node)
    }
  })
  return roots
}

function hasActiveDescendant(node: CollectionTreeNode, activeId: string): boolean {
  return node.children.some(
    (child) => child.id === activeId || hasActiveDescendant(child, activeId),
  )
}

function TreeItem({
  node,
  depth,
  expanded,
  activeId,
  onToggle,
}: {
  node: CollectionTreeNode
  depth: number
  expanded: Set<string>
  activeId: string | undefined
  onToggle: (id: string) => void
}) {
  const hasChildren = node.children.length > 0
  const isAncestorOfActive = !!activeId && hasActiveDescendant(node, activeId)
  const isActive = node.id === activeId
  const isHighlighted = isActive || isAncestorOfActive
  const isExpanded = expanded.has(node.id) || isAncestorOfActive

  if (depth === 0) {
    return (
      <div>
        <div
          className={`flex items-center gap-1 h-10 px-3 rounded-lg text-xs font-medium transition-colors ${
            isHighlighted ? 'bg-slate-900 text-white' : 'text-slate-700 hover:bg-slate-100'
          }`}
        >
          {hasChildren ? (
            <button
              type="button"
              onClick={() => onToggle(node.id)}
              className="flex items-center justify-center w-4 h-4 shrink-0 cursor-pointer"
            >
              {isExpanded ? <ChevronDown size={14} /> : <ChevronRight size={14} />}
            </button>
          ) : (
            <span className="w-4 h-4 shrink-0" />
          )}
          <NavLink
            to={`/collections/${node.id}`}
            className="flex-1 truncate min-w-0"
          >
            {node.name}
          </NavLink>
        </div>

        {hasChildren && isExpanded && (
          <div
            className={`mt-0.5 ml-5 pl-2 flex flex-col gap-0.5 border-l ${
              isHighlighted ? 'border-slate-500' : 'border-slate-200'
            }`}
          >
            {node.children.map((child) => (
              <TreeItem
                key={child.id}
                node={child}
                depth={1}
                expanded={expanded}
                activeId={activeId}
                onToggle={onToggle}
              />
            ))}
          </div>
        )}
      </div>
    )
  }

  // depth >= 1: recursive sub-item with support for further nesting
  return (
    <div>
      <div
        className={`flex items-center gap-1 h-8 px-2 rounded-md text-xs transition-colors ${
          isActive
            ? 'bg-slate-100 text-slate-900 font-semibold'
            : 'text-slate-500 hover:bg-slate-50 hover:text-slate-700'
        }`}
      >
        {hasChildren ? (
          <button
            type="button"
            onClick={() => onToggle(node.id)}
            className="flex items-center justify-center w-4 h-4 shrink-0 cursor-pointer"
          >
            {isExpanded ? <ChevronDown size={12} /> : <ChevronRight size={12} />}
          </button>
        ) : (
          <span className="w-4 h-4 shrink-0" />
        )}
        <NavLink to={`/collections/${node.id}`} className="flex-1 truncate min-w-0">
          {node.name}
        </NavLink>
      </div>

      {hasChildren && isExpanded && (
        <div
          className={`mt-0.5 ml-4 pl-1 flex flex-col gap-0.5 border-l ${
            isHighlighted ? 'border-slate-400' : 'border-slate-200'
          }`}
        >
          {node.children.map((child) => (
            <TreeItem
              key={child.id}
              node={child}
              depth={depth + 1}
              expanded={expanded}
              activeId={activeId}
              onToggle={onToggle}
            />
          ))}
        </div>
      )}
    </div>
  )
}

export default function CollectionsSidebarTree() {
  const { t } = useTranslation()
  const navigate = useNavigate()
  const location = useLocation()

  const { collections } = useCollections()

  const [expanded, setExpanded] = useState<Set<string>>(new Set())

  const toggle = (id: string) =>
    setExpanded((prev) => {
      const next = new Set(prev)
      if (next.has(id)) { next.delete(id) } else { next.add(id) }
      return next
    })

  const tree = buildTree(collections)
  const activeId = location.pathname.match(/^\/collections\/([^/]+)/)?.[1]

  return (
    <>
      <button
        type="button"
        onClick={() => navigate('/dashboard')}
        className="flex items-center gap-2 h-10 px-3 rounded-lg text-xs font-medium text-slate-600 hover:bg-slate-100 hover:text-slate-900 transition-colors cursor-pointer"
      >
        <ArrowLeft size={14} className="shrink-0" />
        {t('nav.back')}
      </button>

      <NavLink
        to="/collections"
        end
        className={({ isActive }) =>
          `flex items-center gap-2.5 h-10 px-3 rounded-lg text-xs font-medium transition-colors ${
            isActive ? 'bg-slate-900 text-white' : 'text-slate-600 hover:bg-slate-100'
          }`
        }
      >
        <Layers size={16} className="shrink-0" />
        {t('nav.collections')}
      </NavLink>

      <div className="mx-3 my-1 border-t border-slate-200" />

      <div className="flex flex-col gap-0.5">
        {tree.map((node) => (
          <TreeItem
            key={node.id}
            node={node}
            depth={0}
            expanded={expanded}
            activeId={activeId}
            onToggle={toggle}
          />
        ))}
      </div>
    </>
  )
}
