ALTER TABLE drawing_qa_record
    ADD COLUMN answer_locations JSONB,
    ADD COLUMN error_message TEXT;
