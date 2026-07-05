ALTER TABLE sys_dict_type
    ADD COLUMN IF NOT EXISTS parent_id BIGINT REFERENCES sys_dict_type(id) ON DELETE CASCADE;

CREATE INDEX IF NOT EXISTS idx_sys_dict_type_parent ON sys_dict_type(parent_id);
