CREATE TABLE pets (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    owner_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name VARCHAR(150) NOT NULL,
    species VARCHAR(20) NOT NULL CHECK (species IN ('DOG', 'CAT', 'OTHER')),
    breed VARCHAR(120),
    gender VARCHAR(20) CHECK (gender IN ('MALE', 'FEMALE', 'UNKNOWN')),
    birth_date DATE,
    weight_kg NUMERIC(5,2) CHECK (weight_kg > 0 AND weight_kg <= 150),
    coat_type VARCHAR(20) CHECK (coat_type IN ('SHORT', 'LONG', 'CURLY')),
    allergen_tags TEXT[] NOT NULL DEFAULT '{}',
    allergies TEXT,
    health_notes TEXT,
    avatar_url TEXT,
    deleted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_pets_owner_active ON pets (owner_id, created_at DESC) WHERE deleted_at IS NULL;
CREATE INDEX idx_pets_allergen_tags ON pets USING GIN (allergen_tags);

CREATE TABLE pet_vaccinations (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    pet_id BIGINT NOT NULL REFERENCES pets(id) ON DELETE CASCADE,
    vaccine_name VARCHAR(150) NOT NULL,
    type VARCHAR(20) NOT NULL CHECK (type IN ('VACCINE', 'DEWORMING')),
    vaccinated_at DATE NOT NULL,
    next_due_at DATE CHECK (next_due_at IS NULL OR next_due_at >= vaccinated_at),
    image_url TEXT,
    source VARCHAR(20) NOT NULL DEFAULT 'MANUAL' CHECK (source IN ('MANUAL', 'OCR')),
    note TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_pet_vaccinations_pet_date ON pet_vaccinations (pet_id, vaccinated_at DESC, id DESC);
