import { useState } from "react";
import { rupees, when } from "../api.js";
import { useLoad } from "../useLoad.js";
import Notice from "../components/Notice.jsx";
import Table from "../components/Table.jsx";

export default function History() {
  const accounts = useLoad("/accounts");
  const [account, setAccount] = useState("");
  const { data, error, reload } = useLoad("/transactions" + (account && "?accountNumber=" + account));

  return (
    <>
      <h1>Transaction history</h1>
      <Notice error={error} />
      <div className="row">
        <select value={account} onChange={(e) => setAccount(e.target.value)} aria-label="Account">
          <option value="">All accounts</option>
          {accounts.data.map((a) => <option key={a.accountNumber}>{a.accountNumber}</option>)}
        </select>
        <button className="secondary" onClick={reload}>Refresh</button>
      </div>
      <Table
        head={["Date", "Reference", "Account", "Type", "Other account", "Amount", "Balance after"]}
        rows={data.map((t) => {
          const out = t.type === "WITHDRAWAL" || t.type === "TRANSFER_OUT";
          return {
            key: t.id,
            cells: [when(t.time), t.reference, t.accountNumber, t.type.replace("_", " "), t.counterparty || "-",
              <span className={out ? "debit" : "credit"}>{out ? "-" : "+"}{rupees(t.amount)}</span>,
              rupees(t.balanceAfter)],
          };
        })}
      />
    </>
  );
}
