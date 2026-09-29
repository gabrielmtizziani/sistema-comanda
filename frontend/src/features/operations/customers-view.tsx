"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus, Search, Users } from "lucide-react";
import { useState } from "react";
import { useAuth } from "@/features/auth/auth-context";
import { operationsApi, type Customer } from "./operations-api";
import styles from "./operations.module.css";

export function CustomersView() {
  const { user } = useAuth();
  const queryClient = useQueryClient();
  const customers = useQuery({ queryKey: ["customers"], queryFn: operationsApi.customers });
  const [search, setSearch] = useState("");
  const [editing, setEditing] = useState<Customer | null>(null);
  const [formOpen, setFormOpen] = useState(false);
  const [name, setName] = useState("");
  const [phone, setPhone] = useState("");
  const [cpf, setCpf] = useState("");
  const [notes, setNotes] = useState("");
  const [error, setError] = useState("");
  const save = useMutation({
    mutationFn: () => {
      const input = { name: name.trim(), phone: phone.trim() || null, cpf: cpf.trim() || null, notes: notes.trim() || null };
      return editing ? operationsApi.updateCustomer(editing.id, input) : operationsApi.createCustomer(input);
    },
    onSuccess: () => { setFormOpen(false); setError(""); queryClient.invalidateQueries({ queryKey: ["customers"] }); },
    onError: (failure: Error) => setError(failure.message),
  });
  const toggle = useMutation({
    mutationFn: ({ id, active }: { id: string; active: boolean }) => operationsApi.customerStatus(id, active),
    onSuccess: () => { setError(""); queryClient.invalidateQueries({ queryKey: ["customers"] }); },
    onError: (failure: Error) => setError(failure.message),
  });
  function open(customer: Customer | null) {
    setEditing(customer); setName(customer?.name ?? ""); setPhone(customer?.phone ?? "");
    setCpf(customer?.cpf ?? ""); setNotes(customer?.notes ?? ""); setError(""); setFormOpen(true);
  }
  const filtered = customers.data?.filter((customer) =>
    [customer.name, customer.phone, customer.cpf].some((value) => value?.toLocaleLowerCase("pt-BR").includes(search.toLocaleLowerCase("pt-BR")))) ?? [];

  return <div className={styles.page}>
    <header className={styles.heading}><div><h1>Clientes</h1><p>Cadastre contatos para associar às comandas, sem obrigar identificação na abertura.</p></div><button className={styles.primary} onClick={() => open(null)}><Plus size={18} /> Novo cliente</button></header>
    {formOpen && <form className={styles.panel} onSubmit={(event) => { event.preventDefault(); if (name.trim()) save.mutate(); }}>
      <h2>{editing ? "Editar cliente" : "Novo cliente"}</h2>
      <div className={styles.fields}><label className={styles.field}><span>Nome *</span><input autoFocus required maxLength={160} value={name} onChange={(event) => setName(event.target.value)} /></label><label className={styles.field}><span>Telefone</span><input maxLength={30} type="tel" value={phone} onChange={(event) => setPhone(event.target.value)} /></label><label className={styles.field}><span>CPF</span><input maxLength={20} value={cpf} onChange={(event) => setCpf(event.target.value)} /></label><label className={`${styles.field} ${styles.full}`}><span>Observações</span><textarea maxLength={1000} rows={2} value={notes} onChange={(event) => setNotes(event.target.value)} /></label></div>
      <div className={styles.formActions}><button type="button" className={styles.secondary} onClick={() => setFormOpen(false)}>Cancelar</button><button className={styles.primary} disabled={save.isPending || !name.trim()}>{save.isPending ? "Salvando..." : "Salvar cliente"}</button></div>
    </form>}
    <label className={styles.search}><Search size={18} /><span className={styles.srOnly}>Buscar cliente</span><input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Buscar por nome, telefone ou CPF" /></label>
    {error && <p className={styles.error} role="alert">{error}</p>}
    {customers.isLoading && <p className={styles.feedback}>Carregando clientes...</p>}
    {customers.isError && <div className={styles.empty}><h2>Falha ao carregar clientes</h2><p>{customers.error.message}</p><button className={styles.secondary} onClick={() => customers.refetch()}>Tentar novamente</button></div>}
    {customers.data && (filtered.length ? <div className={styles.tableWrap}><table className={styles.table}><thead><tr><th>Cliente</th><th>Telefone</th><th>CPF</th><th>Status</th><th>Ações</th></tr></thead><tbody>{filtered.map((customer) => <tr key={customer.id}><td><strong>{customer.name}</strong>{customer.notes && <small>{customer.notes}</small>}</td><td>{customer.phone || "—"}</td><td>{customer.cpf || "—"}</td><td><span className={customer.active ? styles.ok : styles.neutral}>{customer.active ? "Ativo" : "Inativo"}</span></td><td className={styles.actions}><button onClick={() => open(customer)}>Editar</button>{user?.role === "ADMIN" && <button disabled={toggle.isPending} onClick={() => toggle.mutate({ id: customer.id, active: !customer.active })}>{customer.active ? "Desativar" : "Ativar"}</button>}</td></tr>)}</tbody></table></div> : <div className={styles.empty}><Users size={32} /><h2>{search ? "Nenhum cliente encontrado" : "Nenhum cliente ainda"}</h2><p>{search ? "Tente outro termo de busca." : "Você pode abrir comandas sem cliente e cadastrar contatos quando precisar."}</p></div>)}
  </div>;
}
