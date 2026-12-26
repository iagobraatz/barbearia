import { useCallback, useEffect, useState } from 'react'
import { api } from './api'

const hoje = () => new Date().toLocaleDateString('sv-SE')
const listas = [['clienteId', 'Cliente', 'clientes'], ['barbeiroId', 'Barbeiro', 'barbeiros'], ['servicoId', 'Serviço', 'servicos']]

export default function Agenda() {
  const [dia, setDia] = useState(hoje())
  const [itens, setItens] = useState([])
  const [opcoes, setOpcoes] = useState({})
  const [erro, setErro] = useState('')
  const [ocupado, setOcupado] = useState(false)
  const [form, setForm] = useState({})
  const [editando, setEditando] = useState(null)
  const [livres, setLivres] = useState([])
  const { barbeiroId, servicoId } = form
  const ignorar = editando?.id
  const horaEscolhida = livres.includes(form.hora) ? form.hora : ''

  const carregar = useCallback(
    () => dia ? api('/agendamentos?dia=' + dia).then(setItens).catch(x => setErro(x.message))
      : Promise.resolve(), [dia])
  useEffect(() => { carregar() }, [carregar])
  useEffect(() => {
    if (!dia || !barbeiroId || !servicoId) return
    let atual = true
    const consulta = new URLSearchParams({ dia, barbeiroId, servicoId, ...(ignorar && { ignorar }) })
    api('/agendamentos/horarios?' + consulta)
      .then(h => atual && setLivres(h)).catch(x => atual && setErro(x.message))
    return () => { atual = false }
  }, [dia, barbeiroId, servicoId, ignorar, itens])
  useEffect(() => {
    listas.forEach(([, , rota]) =>
      api('/' + rota).then(d => setOpcoes(o => ({ ...o, [rota]: d }))).catch(x => setErro(x.message)))
  }, [])

  async function executar(acao) {
    setOcupado(true)
    try { setErro(''); await acao(); await carregar() } catch (x) { setErro(x.message) }
    setOcupado(false)
  }

  function limpar() {
    setForm({})
    setEditando(null)
  }

  function agendar(e) {
    e.preventDefault()
    const { hora, ...d } = form
    const corpo = { ...d, inicio: `${dia}T${hora}:00` }
    executar(async () => {
      await api(editando ? `/agendamentos/${editando.id}` : '/agendamentos', editando ? 'PUT' : 'POST', corpo)
      limpar()
    })
  }

  function reagendar(a) {
    setEditando(a)
    setForm({ clienteId: a.cliente.id, barbeiroId: a.barbeiro.id, servicoId: a.servico.id, hora: a.inicio.slice(11, 16) })
    window.scrollTo(0, 0)
  }

  function mudarDia(n) {
    const d = new Date((dia || hoje()) + 'T12:00')
    d.setDate(d.getDate() + n)
    setErro('')
    setDia(d.toLocaleDateString('sv-SE'))
  }

  function whatsapp(a) {
    const n = a.cliente.telefone.replace(/\D/g, '')
    const texto = `Olá, ${a.cliente.nome}! Confirmando seu horário em ${a.inicio.slice(0, 10).split('-').reverse().join('/')} às ${a.inicio.slice(11, 16)}.`
    return `https://wa.me/${n.length <= 11 ? '55' + n : n}?text=${encodeURIComponent(texto)}`
  }

  const faturado = itens.filter(a => a.status === 'CONCLUIDO').reduce((s, a) => s + a.precoCobrado, 0)

  return (
    <>
      <h1>Agenda do dia</h1>
      <div className="dias">
        <button onClick={() => mudarDia(-1)}>Anterior</button>
        <button onClick={() => { setErro(''); setDia(hoje()) }}>Hoje</button>
        <button onClick={() => mudarDia(1)}>Próximo</button>
      </div>
      <input aria-label="Data da agenda" type="date" value={dia} onChange={e => { setErro(''); setDia(e.target.value) }} />
      {editando && <p>Reagendando {editando.cliente.nome}. Escolha a data acima e o novo horário.</p>}
      <form onSubmit={agendar}>
        {listas.map(([nome, rotulo, rota]) => (
          <select key={nome} aria-label={rotulo} required value={form[nome] ?? ''}
            onChange={e => setForm({ ...form, [nome]: e.target.value })}>
            <option value="" disabled>{rotulo}</option>
            {opcoes[rota]?.map(o => <option key={o.id} value={o.id}>{o.nome}</option>)}
          </select>
        ))}
        <select aria-label="Horário" required value={horaEscolhida}
          onChange={e => setForm({ ...form, hora: e.target.value })}>
          <option value="" disabled>{barbeiroId && servicoId && !livres.length ? 'Sem horários livres' : 'Horário'}</option>
          {barbeiroId && servicoId && livres.map(h => <option key={h}>{h}</option>)}
        </select>
        <button disabled={ocupado}>{editando ? 'Salvar novo horário' : 'Agendar'}</button>
        {editando && <button type="button" onClick={limpar}>Desistir</button>}
      </form>
      <p className="erro" role="alert">{erro}</p>
      <p>{itens.filter(a => a.status !== 'CANCELADO').length} atendimento(s) no dia. Faturado: {faturado.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })}</p>
      {!itens.length && <p>Nenhum horário neste dia. Use o formulário acima para agendar.</p>}
      <ul>
        {itens.map(a => (
          <li key={a.id} className={a.status}>
            <b>{a.inicio.slice(11, 16)} às {a.fim.slice(11, 16)}</b>
            <span>{a.cliente.nome}: {a.servico.nome} com {a.barbeiro.nome} ({a.status.toLowerCase().replace('concluido', 'concluído')})</span>
            {a.status === 'AGENDADO' && <>
              <button disabled={ocupado} onClick={() => reagendar(a)}>Reagendar</button>
              {a.cliente.telefone?.replace(/\D/g, '').length >= 10 &&
                <a href={whatsapp(a)} target="_blank" rel="noreferrer">WhatsApp</a>}
              <button disabled={ocupado} onClick={() => executar(() => api(`/agendamentos/${a.id}/CONCLUIDO`, 'PATCH'))}>Concluir</button>
              <button disabled={ocupado} onClick={() => executar(() => api(`/agendamentos/${a.id}/CANCELADO`, 'PATCH'))}>Cancelar</button>
            </>}
          </li>
        ))}
      </ul>
    </>
  )
}
