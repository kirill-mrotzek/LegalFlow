ALTER TABLE contract_approvals
    ADD CONSTRAINT uk_contract_approvals_contract_sequence
        UNIQUE (contract_id, sequence_order);
