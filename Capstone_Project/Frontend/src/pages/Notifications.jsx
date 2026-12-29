import { when } from "../api.js";
import { useLoad } from "../useLoad.js";
import Notice from "../components/Notice.jsx";
import Table from "../components/Table.jsx";

export default function Notifications() {
  const { data, error, reload } = useLoad("/notifications");
  return (
    <>
      <h1>Notifications</h1>
      <Notice error={error} />
      <button className="secondary" onClick={reload}>Refresh</button>
      <Table head={["Date", "Message"]} rows={data.map((n) => ({ key: n.id, cells: [when(n.createdAt), n.message] }))} />
    </>
  );
}
