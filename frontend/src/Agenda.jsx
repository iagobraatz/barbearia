import { useEffect, useState } from 'react'
import { api } from './api'

const hoje = () => new Date().toLocaleDateString('sv-SE')
const listas = [['clienteId', 'Cliente', 'clientes'], ['barbeiroId', 'Barbeiro', 'barbeiros'], ['servicoId', 'Serviço', 'servicos']]

export default function Agenda() {
  const [dia, setDia] = useState(hoje())
  const [itens, setItens] = useState([])
  const [opcoes, setOpcoes] = useState({})
  const [erro, setErro] = useState('')
  const [ocupado, setOcupado] = useState(false)

  const carregar = () => api('/agendamentos?dia=' + dia).then(setItens).catch(x => setErro(x.message))
  useEffect(() => { if (dia) carregar() }, [dia])
  useEffect(() => {
    listas.forEach(([, , rota]) =>
      api('/' + rota).then(d => setOpcoes(o => ({ ...o, [rota]: d }))).catch(x => setErro(x.message)))
  }, [])

  async function executar(acao) {
    setOcupado(true)
    try { setErro(''); await acao(); await carregar() } catch (x) { setErro(x.message) }
    setOcupado(false)
  }

  function agendar(e) {
    e.preventDefault()
    const formulario = e.target
    const { hora, ...d } = Object.fromEntries(new FormData(formulario))
    executar(async () => {
      await api('/agendamentos', 'POST', { ...d, inicio: `${dia}T${hora}:00` })
      formulario.reset()
    })
  }

  function mudarDia(n) {
    const d = new Date((dia || hoje()) + 'T12:00')
    d.setDate(d.getDate() + n)
    setErro('')
    setDia(d.toLocaleDateString('sv-SE'))
  }

  function whatsapp(a) {
    const n = a.cliente.telefone.replace(/\D/g, '')
    const texto = `Olá, ${a.cliente.nome}! Confirmando seu horário em ${dia.split('-').reverse().join('/')} às ${a.inicio.slice(11, 16)}.`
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
      <form onSubmit={agendar}>
        {listas.map(([nome, rotulo, rota]) => (
          <select key={nome} aria-label={rotulo} name={nome} required defaultValue="">
            <option value="" disabled>{rotulo}</option>
            {opcoes[rota]?.map(o => <option key={o.id} value={o.id}>{o.nome}</option>)}
          </select>
        ))}
        <input aria-label="Horário" name="hora" type="time" required />
        <button disabled={ocupado}>Agendar</button>
      </form>
      <p className="erro" role="alert">{erro}</p>
      <p>{itens.filter(a => a.status !== 'CANCELADO').length} atendimento(s) no dia. Faturado: {faturado.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })}</p>
      {!itens.length && <p>Nenhum horário neste dia. Use o formulário acima para agendar.</p>}
      <ul>
        {itens.map(a => (
          <li key={a.id} className={a.status}>
            <b>{a.inicio.slice(11, 16)} às {a.fim.slice(11, 16)}</b>
            <span>{a.cliente.nome}: {a.servico.nome} com {a.barbeiro.nome} ({a.status.toLowerCase()})</span>
            {a.status === 'AGENDADO' && <>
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
