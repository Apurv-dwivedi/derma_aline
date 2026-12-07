import { TREATMENTS_DATA, TREATMENT_CATEGORIES } from '../data/treatmentsData';

const LEGACY_PLACEHOLDER_NAMES = new Set([
  'Acne Treatment',
  'Laser Hair Reduction',
  'Anti-Aging Fillers',
  'Chemical Peels',
  'Skin Brightening',
  'Hydrafacial'
]);

const readLocalIdList = (key) => {
  try {
    const parsed = JSON.parse(localStorage.getItem(key) || '[]');
    return Array.isArray(parsed) ? parsed.map(String) : [];
  } catch {
    return [];
  }
};

const resolveCategoryMatch = (rawCategory) => {
  const q = (rawCategory || '').toLowerCase().trim();
  return (
    TREATMENT_CATEGORIES.find(
      (c) =>
        c.id !== 'all' &&
        (c.name.toLowerCase().includes(q) ||
          c.shortName.toLowerCase().includes(q) ||
          c.id === q)
    ) || TREATMENT_CATEGORIES[1]
  );
};

const parsePriceValue = (rawPrice, fallbackValue = 3500) => {
  if (typeof rawPrice === 'number' && !Number.isNaN(rawPrice)) {
    return rawPrice;
  }
  const digits = parseInt(String(rawPrice || '').replace(/[^\d]/g, ''), 10);
  return Number.isNaN(digits) ? fallbackValue : digits;
};

const formatInrPrice = (priceNum) => {
  if (priceNum === null || priceNum === undefined || Number.isNaN(Number(priceNum))) {
    return 'Consultation';
  }
  return `₹${Number(priceNum).toLocaleString('en-IN')}`;
};

/**
 * Merges the 55-item clinic master menu with authoritative database treatments.
 * When a DB row exists for a treatment name, DB `active` status overrides stale localStorage state
 * so Owner portal deactivations/activations apply globally across all sections and devices.
 */
export const mergeClinicTreatments = (
  dbData = [],
  { includeInactive = false, numericPrice = false } = {}
) => {
  const deletedIds = readLocalIdList('derma_deleted_treatment_ids');
  const safeDb = Array.isArray(dbData) ? dbData : [];

  const dbByLowerName = new Map();
  safeDb.forEach((db) => {
    if (db?.name) {
      dbByLowerName.set(db.name.toLowerCase().trim(), db);
    }
  });

  // 1. Merge 55 master treatments with matching DB overrides
  const merged = (TREATMENTS_DATA || []).map((master) => {
    const key = master.name.toLowerCase().trim();
    const match = dbByLowerName.get(key);
    const masterPriceVal = parsePriceValue(master.priceValue ?? master.price, 3500);

    if (match) {
      const dbPriceVal =
        match.price !== null && match.price !== undefined
          ? parsePriceValue(match.price, masterPriceVal)
          : masterPriceVal;
      const catMatch = resolveCategoryMatch(match.category || master.categoryName);
      return {
        ...master,
        id: match.id,
        dbId: match.id,
        name: match.name || master.name,
        displayName: match.name || master.displayName || master.name,
        category: match.category || master.categoryName,
        categoryId: catMatch.id,
        categoryName: catMatch.name,
        subcategory: master.subcategory || match.category || 'Specialized Treatments',
        priceValue: dbPriceVal,
        price: numericPrice ? dbPriceVal : formatInrPrice(dbPriceVal),
        durationMinutes: match.durationMinutes || 45,
        active: match.active !== false,
        image: match.imageUrl || master.image || '/clinic-interior.webp',
        imageUrl: match.imageUrl || master.image || '/clinic-interior.webp',
        description: match.description || master.description || '',
        isMaster: true,
        isFromDb: true
      };
    }

    return {
      ...master,
      category: master.categoryName,
      priceValue: masterPriceVal,
      price: numericPrice ? masterPriceVal : (master.price || formatInrPrice(masterPriceVal)),
      durationMinutes: 45,
      active: true,
      image: master.image || '/clinic-interior.webp',
      imageUrl: master.image || '/clinic-interior.webp',
      description: master.description || '',
      isMaster: true
    };
  });

  // 2. Append custom DB treatments added via Admin Portal (excluding old zero-price seed placeholders)
  safeDb.forEach((db) => {
    if (!db?.name) return;
    const isGenericPlaceholder =
      (db.category === 'Clinical Treatment' && (!db.price || db.price === 0)) ||
      (LEGACY_PLACEHOLDER_NAMES.has(db.name) && (!db.price || db.price === 0));
    if (isGenericPlaceholder) return;

    const exists = merged.some(
      (m) => m.name.toLowerCase().trim() === db.name.toLowerCase().trim()
    );
    if (!exists) {
      const catMatch = resolveCategoryMatch(db.category);
      const dbPriceVal =
        db.price !== null && db.price !== undefined
          ? parsePriceValue(db.price, 4000)
          : 4000;
      merged.unshift({
        id: db.id,
        dbId: db.id,
        name: db.name,
        displayName: db.name,
        category: db.category || 'Specialized Treatments',
        categoryId: catMatch.id,
        categoryName: catMatch.name,
        subcategory: db.category || 'Specialized Treatments',
        pricingNote: 'Clinic Catalogue',
        priceValue: dbPriceVal,
        price: numericPrice ? dbPriceVal : (db.price ? formatInrPrice(dbPriceVal) : 'Consultation'),
        durationMinutes: db.durationMinutes || 45,
        active: db.active !== false,
        image: db.imageUrl || '/clinic-interior.webp',
        imageUrl: db.imageUrl || '/clinic-interior.webp',
        description:
          db.description ||
          'Clinical aesthetic treatment administered by certified Derma Aline specialists.',
        isFromDb: true
      });
    }
  });

  // 3. Exclude deleted and (for public/client/staff portals) inactive treatments
  return merged.filter((t) => {
    const isDeleted =
      deletedIds.includes(String(t.id)) ||
      (t.dbId && deletedIds.includes(String(t.dbId))) ||
      deletedIds.includes(t.name);
    if (isDeleted) return false;
    return includeInactive ? true : t.active !== false;
  });
};
