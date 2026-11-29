
import django.core.validators
import django.db.models.deletion
from django.db import migrations, models


class Migration(migrations.Migration):

    initial = True

    dependencies = [
    ]

    operations = [
        migrations.CreateModel(
            name='Cliente',
            fields=[
                ('codice', models.CharField(max_length=6, primary_key=True, serialize=False, validators=[django.core.validators.RegexValidator(message='Formato corretto: 3 lettere seguite da 3 cifre', regex='^[A-Z]{3}\\d{3}$')])),
                ('codice_fiscale', models.CharField(max_length=16, unique=True, validators=[django.core.validators.RegexValidator(message='Formato corretto: codice fiscale', regex='^[A-Z]{6}\\d{2}[A-Z]\\d{2}[A-Z]\\d{3}[A-Z]$')])),
                ('ragione_sociale', models.CharField(max_length=60)),
                ('indirizzo', models.CharField(max_length=35)),
                ('citta', models.CharField(max_length=20)),
            ],
        ),
        migrations.CreateModel(
            name='Fattura',
            fields=[
                ('numero', models.CharField(max_length=13, primary_key=True, serialize=False, validators=[django.core.validators.RegexValidator(message='Formato corretto: FT-anno-numero', regex='^FT-\\d{4}-\\d{5}$')])),
                ('data', models.CharField(max_length=10, validators=[django.core.validators.RegexValidator(message='Formato atteso: gg/mm/aaaa', regex='^(0[1-9]|[12]\\d|3[01])/(0[1-9]|1[0-2])/\\d{4}$')])),
                ('imponibile', models.DecimalField(decimal_places=2, max_digits=7)),
                ('iva', models.DecimalField(decimal_places=2, max_digits=6)),
                ('totale', models.DecimalField(decimal_places=2, max_digits=7)),
            ],
        ),
        migrations.CreateModel(
            name='Utenza',
            fields=[
                ('codice', models.CharField(max_length=8, primary_key=True, serialize=False, validators=[django.core.validators.RegexValidator(message='Formato corretto: 8 cifre', regex='^\\d{8}$')])),
                ('data_apertura', models.CharField(max_length=10, validators=[django.core.validators.RegexValidator(message='Formato atteso: gg/mm/aaaa', regex='^(0[1-9]|[12]\\d|3[01])/(0[1-9]|1[0-2])/\\d{4}$')])),
                ('indirizzo', models.CharField(max_length=35)),
                ('citta', models.CharField(max_length=20)),
                ('stato', models.CharField(max_length=8)),
                ('data_chiusura', models.CharField(blank=True, default='', max_length=10, validators=[django.core.validators.RegexValidator(message='Formato atteso: gg/mm/aaaa', regex='^(0[1-9]|[12]\\d|3[01])/(0[1-9]|1[0-2])/\\d{4}$')])),
                ('cliente', models.ForeignKey(on_delete=django.db.models.deletion.PROTECT, to='app.cliente')),
            ],
        ),
        migrations.CreateModel(
            name='Lettura',
            fields=[
                ('id', models.BigAutoField(auto_created=True, primary_key=True, serialize=False, verbose_name='ID')),
                ('numero', models.CharField(max_length=8, validators=[django.core.validators.RegexValidator(message='Formato corretto: 8 cifre', regex='^\\d{8}$')])),
                ('data', models.CharField(max_length=10, validators=[django.core.validators.RegexValidator(message='Formato atteso: gg/mm/aaaa', regex='^(0[1-9]|[12]\\d|3[01])/(0[1-9]|1[0-2])/\\d{4}$')])),
                ('valore', models.PositiveIntegerField()),
                ('fattura', models.ForeignKey(blank=True, default=None, null=True, on_delete=django.db.models.deletion.PROTECT, to='app.fattura')),
                ('utenza', models.ForeignKey(on_delete=django.db.models.deletion.PROTECT, to='app.utenza')),
            ],
            options={
                'constraints': [models.UniqueConstraint(fields=('numero', 'utenza'), name='unique_lettura_utenza')],
            },
        ),
    ]
