# 0028 · Axe and spade quality

Proposed for [mining efficiency](../specs/51-mining-efficiency.md). Generator 30 has one free item value below foundation. Four new item IDs for axe and spade upgrades would require changing the catalog or moving the foundation marker. Storing quality separately by slot risks losing it during transfers.

Keep each head on its existing tool token. The low byte holds 1–64 for basic, 65–128 for iron and 129–192 for cobalt. Subtract the band offset to display condition and break the tool at one remaining use. Stage equipment mirrors only the decoded condition. The original 64-use range needs no conversion.

Use matching protocol 47 desktops and hosts. Earlier versions could reject upgraded tokens or display an incorrect condition. Keep backups before upgrading. Test bench costs, last-use breakage, storage and rejoining. Revisit the representation before increasing durability, adding more head types or extending the catalog.
