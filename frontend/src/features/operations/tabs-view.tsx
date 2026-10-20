"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ArrowRight, ClipboardList, Plus, Search, X } from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useId, useRef, useState } from "react";
import { money } from "@/features/catalog/catalog-api";
import { operationsApi, statusLabel, tabNumber, type TabStatus } from "./operations-api";
import styles from "./operations.module.css";

export function TabsView({ initialTableFilter, initialNewTableId, initialNew = false }: { initialTableFilter: string; initialNewTableId: string; initialNew?: boolean }) {
  const router = useRouter();
  const queryClient = useQueryClient();
  const [search, setSearch] = useState("");
  const [status, setStatus] = useState<TabStatus | "ALL">(initialTableFilter ? "ALL" : "OPEN");
  const [tableFilter, setTableFilter] = useState(initialTableFilter);
  const [page, setPage] = useState(0);
  const [formOpen, setFormOpen] = useState(Boolean(initialNewTableId) || initialNew);
  const [customerId, setCustomerId] = useState("");
  const [customerSearch, setCustomerSearch] = useState("");
  const [customerPickerOpen, setCustomerPickerOpen] = useState(false);
  const [activeCustomerIndex, setActiveCustomerIndex] = useState(-1);
  const [customerError, setCustomerError] = useState("");
  const customerListId = useId();
  const customerDialogTitleId = useId();
  const customerDialogRef = useRef<HTMLDialogElement>(null);
  const newCustomerNameRef = useRef<HTMLInputElement>(null);
  const [newCustomerName, setNewCustomerName] = useState("");
  const [newCustomerPhone, setNewCustomerPhone] = useState("");
  const [newCustomerNotes, setNewCustomerNotes] = useState("");
  const [tableId, setTableId] = useState(initialNewTableId);
  const [notes, setNotes] = useState("");
  const params = new URLSearchParams({ page: String(page), size: "20" });
  if (search.trim()) params.set("search", search.trim());
  if (status !== "ALL") params.set("status", status);
  if (tableFilter) params.set("tableId", tableFilter);
  const tabs = useQuery({ queryKey: ["tabs", params.toString()], queryFn: () => operationsApi.tabs(params) });
  const tables = useQuery({ queryKey: ["tables"], queryFn: operationsApi.tables });
  const customers = useQuery({ queryKey: ["customers"], queryFn: operationsApi.customers, enabled: formOpen });
  const customerTerm = customerSearch.trim().normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLocaleLowerCase("pt-BR");
  const phoneTerm = /^[+\d\s()-]+$/.test(customerSearch.trim()) ? customerSearch.replace(/\D/g, "") : "";
  const filteredCustomers = customers.data?.filter((customer) => customer.active && (!customerTerm ||
    customer.name.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLocaleLowerCase("pt-BR").includes(customerTerm) ||
    Boolean(phoneTerm && customer.phone?.replace(/\D/g, "").includes(phoneTerm)))) ?? [];
  const chooseCustomer = (id: string, name = "") => {
    setCustomerId(id);
    setCustomerSearch(name);
    setCustomerPickerOpen(false);
    setActiveCustomerIndex(-1);
    setCustomerError("");
  };
  const createCustomer = useMutation({
    mutationFn: () => operationsApi.createCustomer({ name: newCustomerName.trim(), phone: newCustomerPhone.trim() || null, notes: newCustomerNotes.trim() || null }),
    onSuccess: (customer) => {
      chooseCustomer(customer.id, customer.name);
      queryClient.invalidateQueries({ queryKey: ["customers"] });
      customerDialogRef.current?.close();
    },
  });
  const showCustomerDialog = () => {
    setNewCustomerName(customerId || phoneTerm ? "" : customerSearch.trim());
    setNewCustomerPhone("");
    setNewCustomerNotes("");
    createCustomer.reset();
    setCustomerPickerOpen(false);
    setActiveCustomerIndex(-1);
    customerDialogRef.current?.showModal();
    newCustomerNameRef.current?.focus();
  };
  const open = useMutation({
    mutationFn: () => operationsApi.openTab({ customerId: customerId || null, tableId: tableId || null, notes: notes.trim() || null }),
    onSuccess: (tab) => { queryClient.invalidateQueries({ queryKey: ["tabs"] }); queryClient.invalidateQueries({ queryKey: ["tables"] }); router.push(`/comandas/${tab.id}`); },
  });

  return <div className={styles.page}>
    <header className={styles.heading}><div><h1>Comandas</h1><p>Acompanhe o atendimento e abra uma comanda em poucos passos.</p></div><button className={styles.primary} onClick={() => setFormOpen((value) => !value)}><Plus size={18} /> Nova comanda</button></header>
    {formOpen && <form className={styles.panel} onSubmit={(event) => { event.preventDefault(); if (customerSearch.trim() && !customerId) { setCustomerError("Selecione um cliente da lista ou limpe a busca para abrir sem cliente."); setCustomerPickerOpen(true); return; } open.mutate(); }}>
      <h2>Nova comanda</h2>
      <div className={styles.fields}>
        <label className={styles.field}><span>Mesa (opcional)</span><select value={tableId} onChange={(event) => setTableId(event.target.value)}><option value="">Balcão / sem mesa</option>{tables.data?.filter((table) => table.status === "FREE" || table.id === tableId).map((table) => <option key={table.id} value={table.id}>Mesa {table.number}{table.name ? ` · ${table.name}` : ""}</option>)}</select></label>
        <div className={styles.customerPicker}>
          <label className={styles.field} htmlFor="tab-customer"><span>Cliente (opcional)</span></label>
          <div className={styles.customerCombo}>
            <input id="tab-customer" role="combobox" aria-autocomplete="list" aria-expanded={customerPickerOpen} aria-controls={customerListId} aria-activedescendant={customerPickerOpen && activeCustomerIndex >= 0 ? `${customerListId}-${activeCustomerIndex}` : undefined} aria-invalid={Boolean(customerError)} aria-describedby={customerError ? `${customerListId}-error` : undefined} value={customerSearch} onFocus={(event) => { setCustomerPickerOpen(true); event.currentTarget.select(); }} onChange={(event) => { setCustomerSearch(event.target.value); setCustomerId(""); setCustomerError(""); setCustomerPickerOpen(true); setActiveCustomerIndex(-1); }} onBlur={() => setCustomerPickerOpen(false)} onKeyDown={(event) => {
              if (event.key === "Escape") { event.preventDefault(); setCustomerPickerOpen(false); setActiveCustomerIndex(-1); return; }
              if (event.key === "ArrowDown" || event.key === "ArrowUp") { event.preventDefault(); setCustomerPickerOpen(true); setActiveCustomerIndex((index) => event.key === "ArrowDown" ? (index + 1) % (filteredCustomers.length + 2) : (index <= 0 ? filteredCustomers.length + 1 : index - 1)); return; }
              if (event.key === "Enter" && customerPickerOpen && activeCustomerIndex >= 0) { event.preventDefault(); if (activeCustomerIndex === filteredCustomers.length) showCustomerDialog(); else { const selected = filteredCustomers[activeCustomerIndex]; chooseCustomer(selected?.id ?? "", selected?.name ?? ""); } }
            }} placeholder="Buscar por nome ou telefone" autoComplete="off" />
            {customerId && <button type="button" className={styles.customerClear} aria-label="Remover cliente" onPointerDown={(event) => event.preventDefault()} onClick={() => chooseCustomer("")}><X size={16} /></button>}
            {customerPickerOpen && <div id={customerListId} role="listbox" aria-label="Clientes" className={styles.customerOptions}>
              {filteredCustomers.map((customer, index) => <button key={customer.id} id={`${customerListId}-${index}`} type="button" role="option" aria-selected={customer.id === customerId} className={index === activeCustomerIndex ? styles.customerOptionActive : ""} onPointerDown={(event) => { event.preventDefault(); chooseCustomer(customer.id, customer.name); }} onClick={() => chooseCustomer(customer.id, customer.name)}>{customer.name}{customer.phone && <small>{customer.phone}</small>}</button>)}
              {customerTerm && filteredCustomers.length === 0 && <p className={styles.customerNoResults}>Nenhum cliente encontrado.</p>}
              <button id={`${customerListId}-${filteredCustomers.length}`} type="button" role="option" aria-selected={false} className={`${styles.customerCreateOption} ${activeCustomerIndex === filteredCustomers.length ? styles.customerOptionActive : ""}`} onPointerDown={(event) => event.preventDefault()} onClick={showCustomerDialog}><Plus size={16} /> Cadastrar novo cliente</button>
              <button id={`${customerListId}-${filteredCustomers.length + 1}`} type="button" role="option" aria-selected={!customerId && !customerSearch.trim()} className={activeCustomerIndex === filteredCustomers.length + 1 ? styles.customerOptionActive : ""} onPointerDown={(event) => { event.preventDefault(); chooseCustomer(""); }} onClick={() => chooseCustomer("")}>Sem cliente</button>
            </div>}
          </div>
          {customers.isLoading && <small className={styles.customerHint}>Carregando clientes...</small>}
          {customers.isError && <small className={styles.customerHint}>Não foi possível carregar os clientes. <button type="button" onClick={() => customers.refetch()}>Tentar novamente</button></small>}
          {customerError && <small id={`${customerListId}-error`} className={styles.customerError} role="alert">{customerError}</small>}
        </div>
        <label className={`${styles.field} ${styles.full}`}><span>Observações</span><textarea rows={2} maxLength={1500} value={notes} onChange={(event) => setNotes(event.target.value)} placeholder="Informações importantes para o atendimento" /></label>
      </div>
      {open.isError && <p className={styles.error} role="alert">{open.error.message}</p>}
      <div className={styles.formActions}><button type="button" className={styles.secondary} onClick={() => setFormOpen(false)}>Cancelar</button><button className={styles.primary} disabled={open.isPending}>{open.isPending ? "Abrindo..." : "Abrir comanda"}</button></div>
    </form>}
    <dialog ref={customerDialogRef} className={styles.customerDialog} aria-labelledby={customerDialogTitleId} onCancel={(event) => { if (createCustomer.isPending) event.preventDefault(); }} onClose={() => createCustomer.reset()}>
      <form onSubmit={(event) => { event.preventDefault(); if (newCustomerName.trim() && !createCustomer.isPending) createCustomer.mutate(); }}>
        <div className={styles.customerDialogHeader}><div><h2 id={customerDialogTitleId}>Cadastrar cliente</h2><p>O cliente será selecionado nesta comanda após o cadastro.</p></div><button type="button" className={styles.customerDialogClose} aria-label="Fechar cadastro de cliente" disabled={createCustomer.isPending} onClick={() => customerDialogRef.current?.close()}><X size={20} /></button></div>
        <div className={styles.customerDialogFields}>
          <label className={styles.field}><span>Nome *</span><input ref={newCustomerNameRef} required maxLength={160} value={newCustomerName} onChange={(event) => setNewCustomerName(event.target.value)} /></label>
          <label className={styles.field}><span>Telefone (opcional)</span><input type="tel" maxLength={30} value={newCustomerPhone} onChange={(event) => setNewCustomerPhone(event.target.value)} /></label>
          <label className={styles.field}><span>Observações</span><textarea rows={2} maxLength={1000} value={newCustomerNotes} onChange={(event) => setNewCustomerNotes(event.target.value)} /></label>
        </div>
        {createCustomer.isError && <p className={styles.error} role="alert">{createCustomer.error.message}</p>}
        <div className={styles.formActions}><button type="button" className={styles.secondary} disabled={createCustomer.isPending} onClick={() => customerDialogRef.current?.close()}>Cancelar</button><button className={styles.primary} disabled={createCustomer.isPending || !newCustomerName.trim()}>{createCustomer.isPending ? "Salvando..." : "Cadastrar e selecionar"}</button></div>
      </form>
    </dialog>
    <div className={styles.toolbar}><label className={styles.search}><Search size={18} /><span className={styles.srOnly}>Buscar comanda</span><input value={search} onChange={(event) => { setSearch(event.target.value); setPage(0); }} placeholder="Cliente, mesa ou número" /></label><label className={styles.field}><span>Status</span><select value={status} onChange={(event) => { setStatus(event.target.value as TabStatus | "ALL"); setPage(0); }}><option value="OPEN">Abertas</option><option value="WAITING_PAYMENT">Aguardando pagamento</option><option value="CLOSED">Fechadas</option><option value="CANCELLED">Canceladas</option><option value="ALL">Todas</option></select></label><label className={styles.field}><span>Mesa</span><select value={tableFilter} onChange={(event) => { setTableFilter(event.target.value); setPage(0); }}><option value="">Todas</option>{tables.data?.map((table) => <option key={table.id} value={table.id}>Mesa {table.number}</option>)}</select></label></div>
    {tabs.isLoading && <p className={styles.feedback}>Carregando comandas...</p>}
    {tabs.isError && <div className={styles.empty}><h2>Falha ao carregar comandas</h2><p>{tabs.error.message}</p><button className={styles.secondary} onClick={() => tabs.refetch()}>Tentar novamente</button></div>}
    {tabs.data && (tabs.data.content.length ? <><div className={styles.tabList}>{tabs.data.content.map((tab) => <Link className={styles.tabRow} href={`/comandas/${tab.id}`} key={tab.id}><div className={styles.tabIdentity}><strong>{tab.customerName || "Sem cliente"}</strong><small>Comanda {tabNumber(tab.number)} · {tab.tableNumber ? `Mesa ${tab.tableNumber}` : "Balcão"}</small></div><span className={tab.status === "OPEN" ? styles.ok : tab.status === "WAITING_PAYMENT" ? styles.warning : styles.neutral}>{statusLabel[tab.status]}</span><span className={styles.tabTime}>{new Date(tab.openedAt).toLocaleString("pt-BR", { dateStyle: "short", timeStyle: "short" })}</span><strong className={styles.amount}>{money(tab.total)}</strong><ArrowRight size={18} /></Link>)}</div><div className={styles.pagination}><span>{tabs.data.totalElements} comanda{tabs.data.totalElements === 1 ? "" : "s"}</span><div><button className={styles.secondary} disabled={page === 0} onClick={() => setPage((value) => value - 1)}>Anterior</button><button className={styles.secondary} disabled={page + 1 >= tabs.data.totalPages} onClick={() => setPage((value) => value + 1)}>Próxima</button></div></div></> : <div className={styles.empty}><ClipboardList size={32} /><h2>Nenhuma comanda encontrada</h2><p>{search || status !== "OPEN" || tableFilter ? "Ajuste os filtros para encontrar outras comandas." : "Abra a primeira comanda para começar o atendimento."}</p></div>)}
  </div>;
}
