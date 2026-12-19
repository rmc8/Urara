import { defineCollection, z } from 'astro:content';
import { glob } from 'astro/loaders';

const blog = defineCollection({
  loader: glob({ pattern: '**/*.md', base: './src/content/blog' }),
  schema: z.object({
    title: z.string(),
    description: z.string(),
    pubDate: z.coerce.date(),
    lang: z.enum(['en', 'ja', 'de', 'es', 'fr', 'ko', 'pt']).default('ja'),
    draft: z.boolean().default(false),
    standardDocumentUri: z.string().optional(),
  }),
});

export const collections = { blog };
