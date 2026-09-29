"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus, Utensils } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { useAuth } from "@/features/auth/auth-context";
import { operationsApi, tableStatusLabel, type RestaurantTable } from "./operations-api";
import styles from "./operations.module.css";

export function TablesView() {
  const { user } = useAuth();
  const queryClient = useQueryClient();
  const tables = useQuery({ queryKey: ["tables"], queryFn: operationsApi.tables });
  const [editing, setEditing] = useState<RestaurantTable | null>(null);
  const [formOpen, setFormOpen] = useState(false);
  const [number, setNumber] = useState("");
  const [name, setName] = useState("");
  const [error, setError] = useState("");
  const save = useMutation({
    mutationFn: () => editing ? operationsApi.updateTable(editing.id, { number: Number(number), name: name.trim() || null }) : operationsApi.createTable({ number: Number(number), name: name.trim() || null }),
    onSuccess: () => { setFormOpen(false); setError(""); queryClient.invalidateQueries({ queryKey: ["tables"] }); },
    onError: (failure: Error) => setError(failure.message),
  });
  const status = useMutation({
    mutationFn: ({ id, next }: { id: string; next: RestaurantTable["status"] }) => operationsApi.tableStatus(id, next),
    onSuccess: () => { setError(""); queryClient.invalidateQueries({ queryKey: ["tables"] }); },
    onError: (failure: Error) => setError(failure.message),
  });
  function open(table: RestaurantTable | null) { setEditing(table); setNumber(String(table?.number ?? "")); setName(table?.name ?? ""); setError(""); setFormOpen(true); }

  return <div className={styles.page}>
    <header className={styles.heading}><div><h1>Mesas</h1><p>Disponibilidade atualizada automaticamente ao abrir ou transferir comandas.</p></div>{user?.role === "ADMIN" && <button className={styles.primary} onClick={() => open(null)}><Plus size={18} /> Nova mesa</button>}</header>
    {formOpen && <form className={styles.panel} onSubmit={(event) => { event.preventDefault(); if (Number(number) > 0) save.mutate(); }}><h2>{editing ? "Editar mesa" : "Nova mesa"}</h2><div className={styles.fields}><label className={styles.field}><span>Número *</span><input autoFocus required type="number" min="1" step="1" value={number} onChange={(event) => setNumber(event.target.value)} /></label><label className={styles.field}><span>Nome (opcional)</span><input maxLength={80} placeholder="Ex.: Varanda" value={name} onChange={(event) => setName(event.target.value)} /></label></div><div className={styles.formActions}><button type="button" className={styles.secondary} onClick={() => setFormOpen(false)}>Cancelar</button><button className={styles.primary} disabled={save.isPending || Number(number) < 1}>Salvar mesa</button></div></form>}
    {error && <p className={styles.error} role="alert">{error}</p>}
    {tables.isLoading && <p className={styles.feedback}>Carregando mesas...</p>}
    {tables.isError && <div className={styles.empty}><h2>Falha ao carregar mesas</h2><p>{tables.error.message}</p><button className={styles.secondary} onClick={() => tables.refetch()}>Tentar novamente</button></div>}
    {tables.data && (tables.data.length ? <div className={styles.tableGrid}>{tables.data.map((table) => <article className={styles.tableCard} key={table.id}><div className={styles.tableCardTop}><Utensils size={19} /><span className={table.status === "FREE" ? styles.ok : table.status === "OCCUPIED" ? styles.warning : styles.neutral}>{tableStatusLabel[table.status]}</span></div><h2>Mesa {String(table.number).padStart(2, "0")}</h2><p>{table.name || "Sem nome adicional"}</p><div className={styles.tableCardActions}>{table.status === "OCCUPIED" ? <Link href={`/comandas?tableId=${table.id}`}>Ver comanda</Link> : table.status === "FREE" ? <Link href={`/comandas?newTableId=${table.id}`}>Abrir comanda</Link> : null}{user?.role === "ADMIN" && <><button onClick={() => open(table)}>Editar</button>{table.status !== "OCCUPIED" && <select aria-label={`Alterar status da mesa ${table.number}`} value={table.status} disabled={status.isPending} onChange={(event) => status.mutate({ id: table.id, next: event.target.value as RestaurantTable["status"] })}><option value="FREE">Livre</option><option value="RESERVED">Reservada</option><option value="INACTIVE">Inativa</option></select>}</>}</div></article>)}</div> : <div className={styles.empty}><Utensils size={32} /><h2>Nenhuma mesa cadastrada</h2><p>Cadastre mesas ou use comandas sem mesa para atendimento de balcão.</p></div>)}
  </div>;
}
