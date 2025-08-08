import Link from 'next/link';

export default function Home({propsList}) {
  return (
    <div style={{padding:20}}>
      <h1>Property Hub — Lista</h1>
      <ul>
        {propsList.map(p => (
          <li key={p._id}>
            <Link href={`/property/${p._id}`}><a>{p.title} — {p.price} {p.currency}</a></Link>
          </li>
        ))}
      </ul>
    </div>
  );
}

export async function getServerSideProps() {
  const res = await fetch(`${process.env.BACKEND_URL || 'http://localhost:4000'}/api/properties`);
  const propsList = await res.json();
  return { props: { propsList } };
}
